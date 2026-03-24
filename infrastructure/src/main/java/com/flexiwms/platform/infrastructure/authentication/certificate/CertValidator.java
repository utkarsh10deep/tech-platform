package com.flexiwms.platform.infrastructure.authentication.certificate;

import com.flexiwms.platform.infrastructure.authentication.MutualTlsAuthentication;
import com.flexiwms.platform.infrastructure.authentication.TlsAuthentication;
import com.flexiwms.platform.infrastructure.operation.OperationConstants;
import com.flexiwms.platform.infrastructure.utils.MaintenanceTaskScheduler;
import com.flexiwms.platform.infrastructure.utils.MetricsUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public class CertValidator {

    private static final Logger LOGGER = LogManager.getLogger(CertValidator.class);
    private static final CertValidator instance = createInstance();

    private static final int THIRTY_DAYS = 30;
    private static final int NINETY_DAYS = 90;
    private static final int CHECK_INTERVAL_HOURS = 6;

    private final CertificateReporter certificateReporter;
    private final Map<String, KeystoreInfo> pathToKeystoreInfo = new ConcurrentHashMap<>();
    private final Supplier<Instant> currentInstantSupplier;
    private final ScheduledExecutorService scheduledExecutorService;

    public static CertValidator getInstance() {
        return instance;
    }

    public void register(String registrant, String certFilePath, String password) {
        try {
            scheduledExecutorService.execute(() ->
                    registerHelper(registrant, certFilePath, password));
        } catch (Exception e) {
            certificateReporter.reportUnableToCheckKeystore(certFilePath, registrant, e);
        }
    }

    public void register(String registrant, TlsAuthentication tlsAuth) {
        register(registrant, tlsAuth.getTrustStorePath(), tlsAuth.getTrustStorePassword());
    }

    public void register(String registrant, MutualTlsAuthentication mTlsAuth) {
        register(registrant, mTlsAuth.getTrustStorePath(), mTlsAuth.getTrustStorePassword());
        register(registrant, mTlsAuth.getKeyStorePath(), mTlsAuth.getKeyStorePassword());
    }

    private void registerHelper(String registrant, String certFilePath, String password) {
        KeystoreInfo keystoreInfo;
        try {
            keystoreInfo = KeystoreInfo.from(certFilePath, password.toCharArray());
        } catch (Exception e) {
            certificateReporter.reportUnableToCheckKeystore(certFilePath, registrant, e);
            return;
        }

        if (registerKeystoreInfo(certFilePath, keystoreInfo)) {
            certificateReporter.reportCertificateFileRegistered(registrant, certFilePath);
        } else {
            certificateReporter.reportCertificateFilePreviouslyRegistered(registrant, certFilePath);
        }
    }

    record CheckIntervalConfig(long initialDelay, long period, TimeUnit unit) {}

    private static CertValidator createInstance() {
        ScheduledExecutorService scheduledExecutorService =
                MaintenanceTaskScheduler.getInstance().getScheduledExecutorService();

        var config = new CheckIntervalConfig(
                CHECK_INTERVAL_HOURS,
                CHECK_INTERVAL_HOURS,
                TimeUnit.HOURS
        );

        Supplier<Instant> currentInstantSupplier = Instant::now;
        CertificateReporter reporter = new LoggerCertificateReporter(LOGGER);

        return createInstance(scheduledExecutorService, config, currentInstantSupplier, reporter);
    }

    static CertValidator createInstance(ScheduledExecutorService scheduledExecutorService,
                                        CheckIntervalConfig config,
                                        Supplier<Instant> currentInstantSupplier,
                                        CertificateReporter certificateReporter) {

        CertValidator certValidator =
                new CertValidator(scheduledExecutorService, currentInstantSupplier, certificateReporter);

        certValidator.initCheckInterval(config);
        return certValidator;
    }

    private CertValidator(ScheduledExecutorService scheduledExecutorService,
                          Supplier<Instant> currentInstantSupplier,
                          CertificateReporter certificateReporter) {
        this.scheduledExecutorService = scheduledExecutorService;
        this.currentInstantSupplier = currentInstantSupplier;
        this.certificateReporter = certificateReporter;
    }

    private void initCheckInterval(CheckIntervalConfig config) {
        scheduledExecutorService.scheduleWithFixedDelay(
                this::periodicCheck,
                config.initialDelay(),
                config.period(),
                config.unit()
        );

        LOGGER.info("Certificate Validator initialized with periodic check every {} {}",
                config.period(), config.unit());
    }

    boolean registerKeystoreInfo(String keystorePath, KeystoreInfo keystoreInfo) {
        KeystoreInfo previousValue = pathToKeystoreInfo.putIfAbsent(keystorePath, keystoreInfo);
        if (previousValue == null) {
            Instant atTime = currentInstantSupplier.get();
            logAllCertificateValidityMessages(keystoreInfo, atTime);
            return true;
        } else {
            return false;
        }
    }

    static Validity getCertValidity(CertificateInfo certInfo, Instant atTime) {
        Instant notBefore = certInfo.notBefore();
        Instant notAfter = certInfo.notAfter();

        if (atTime.isBefore(notBefore)) {
            return Validity.NOT_YET_VALID;
        } else if (atTime.isAfter(notAfter)) {
            return Validity.EXPIRED;
        }

        long daysToExpire = certInfo.daysToExpire(atTime);

        if (daysToExpire < THIRTY_DAYS) {
            return Validity.VALID_EXPIRING_VERY_SOON;
        } else if (daysToExpire < NINETY_DAYS) {
            return Validity.VALID_EXPIRING_SOON;
        } else {
            return Validity.VALID;
        }
    }

    static boolean allValid(KeystoreInfo keystoreInfo, Instant atTime) {
        var certInfoMap = keystoreInfo.aliasToCertificateInfoMap();

        if (certInfoMap.isEmpty()) {
            return false;
        }

        boolean allValid = true;
        for (var certInfo : certInfoMap.values()) {
            if (getCertValidity(certInfo, atTime) != Validity.VALID) {
                allValid = false;
            }
        }

        return allValid;
    }

    private void logAllCertificateValidityMessages(KeystoreInfo keystoreInfo, Instant atTime) {
        logCertificateValidityMessages(keystoreInfo, atTime, true);
    }

    private void logCertificateValidityMessages(KeystoreInfo keystoreInfo,
                                                Instant atTime,
                                                boolean includeInfoMessages) {

        var certInfoMap = keystoreInfo.aliasToCertificateInfoMap();

        if (certInfoMap.isEmpty()) {
            certificateReporter.reportNoCertificatesFound(keystoreInfo.path());
        }

        for (var certInfo : certInfoMap.values()) {
            var validity = getCertValidity(certInfo, atTime);
            long daysToExpire = certInfo.daysToExpire(atTime);

            switch (validity) {
                case NOT_YET_VALID, EXPIRED ->
                        certificateReporter.reportInvalidCertificate(
                                keystoreInfo.path(),
                                validity.toString(),
                                certInfo.toSummaryString());

                case VALID_EXPIRING_VERY_SOON ->
                        certificateReporter.reportExpiringVerySoonCertificate(
                                keystoreInfo.path(),
                                daysToExpire,
                                certInfo.toSummaryString());

                case VALID_EXPIRING_SOON ->
                        certificateReporter.reportExpiringSoonCertificate(
                                keystoreInfo.path(),
                                daysToExpire,
                                certInfo.toSummaryString());

                case VALID -> {
                    if (includeInfoMessages) {
                        certificateReporter.reportValidCertificate(
                                keystoreInfo.path(),
                                daysToExpire,
                                certInfo.toSummaryString());
                    }
                }

                default ->
                        certificateReporter.reportUnableToDetermineValidity(keystoreInfo.path());
            }

            MetricsUtil.createAndRecordGaugeMetric(
                    OperationConstants.CERTIFICATE_VALIDATOR,
                    OperationConstants.CERTIFICATE_DAYS_UNTIL_EXPIRY,
                    certInfo.commonName(),
                    daysToExpire
            );
        }
    }

    void periodicCheck() {
        Instant atTime = currentInstantSupplier.get();

        for (var keystoreInfo : pathToKeystoreInfo.values()) {
            if (!allValid(keystoreInfo, atTime)) {
                logCertificateValidityMessages(keystoreInfo, atTime, false);
            }
        }
    }
}
