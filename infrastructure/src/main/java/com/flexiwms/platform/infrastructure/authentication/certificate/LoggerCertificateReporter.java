package com.flexiwms.platform.infrastructure.authentication.certificate;

import org.apache.logging.log4j.Logger;

public class LoggerCertificateReporter implements CertificateReporter {

    private final Logger log;

    public LoggerCertificateReporter(Logger log) {
        this.log = log;
    }

    @Override
    public void reportNoCertificatesFound(String keystorePath) {
        log.error("No Certificates found in file {}", keystorePath);
    }

    @Override
    public void reportInvalidCertificate(String keystorePath, String validity, String certSummary) {
        log.error("Invalid Certificate found in file {}, status={}, certificate info: {}",
                keystorePath, validity, certSummary);
    }

    @Override
    public void reportExpiringVerySoonCertificate(String keystorePath, long daysToExpire, String certSummary) {
        log.error("Valid but Expiring_Very_Soon Certificate found in file {}, days to expire: {}, certificate info: {}",
                keystorePath, daysToExpire, certSummary);
    }

    @Override
    public void reportExpiringSoonCertificate(String keystorePath, long daysToExpire, String certSummary) {
        log.warn("Valid but Expiring_Soon Certificate found in file {}, days to expire: {}, certificate info: {}",
                keystorePath, daysToExpire, certSummary);
    }

    @Override
    public void reportValidCertificate(String keystorePath, long daysToExpire, String certSummary) {
        log.info("Valid Certificate found in file {}, days to expire: {}, certificate info: {}",
                keystorePath, daysToExpire, certSummary);
    }

    @Override
    public void reportUnableToDetermineValidity(String keystorePath) {
        log.error("Unable to determine validity of certificate found in file {}", keystorePath);
    }

    @Override
    public void reportCertificateFileRegistered(String registrant, String certFilePath) {
        log.info("Certificate File registered successfully, registrant={}, pathToFile={}",
                registrant, certFilePath);
    }

    @Override
    public void reportCertificateFilePreviouslyRegistered(String registrant, String certFilePath) {
        log.warn("Certificate File previously registered, attempted registrant={}, pathToFile={}",
                registrant, certFilePath);
    }

    @Override
    public void reportUnableToCheckKeystore(String certFilePath, String registrant, Exception e) {
        log.error("Unable to check validity of keystore file {} registered by {}. Exception = {}",
                certFilePath, registrant, e);
    }
}
