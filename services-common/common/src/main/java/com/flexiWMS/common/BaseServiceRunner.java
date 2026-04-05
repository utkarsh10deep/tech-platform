package com.flexiwms.common;

import com.google.common.base.Strings;
import com.flexiwms.common.filechangelistener.FileObserverManager;
import com.flexiwms.common.utils.HandlerHelper;
import com.flexiwms.core.common.Logging;
import com.flexiwms.core.common.Metrics;
import com.flexiwms.core.common.MetricsProperties;
import com.flexiwms.core.common.SystemConfiguration;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.BasicAuthentication;
import com.flexiwms.platform.infrastructure.logging.LogSettings;
import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;
import com.flexiwms.platform.infrastructure.utils.IsolationBoundaryTag;
import com.flexiwms.platform.infrastructure.utils.ObjectPoolSettings;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.flexiwms.common.CommonConfig.KEY_VALUE_SEPARATOR;
import static com.flexiwms.common.CommonConfig.getScopedMultiLineConfig;
import static com.flexiwms.common.utils.MTLSUtil.setUpMTLSAuth;
import static com.flexiwms.platform.infrastructure.Settings.ISOLATION_BOUNDARY_TAG;

public class BaseServiceRunner {

    public static final String LOGGING_LEVELS = "logging.levels";
    public static final String SYSTEM_PROPERTIES = "system.properties";
    public static final String LOG_STATIC_ENTRIES = "log.entries.static";

    static {
        LogSettings.getInstance().configureLogger(
                LogSettings.LogLayout.valueOf(EnvironmentUtils
                        .getSystemPropertyWithFallback(String.class, "logLayout", "JSON_LAYOUT"))
        );

        initStaticContextEntries();
        SystemConfiguration.Properties.apply(getScopedMultiLineConfig(SYSTEM_PROPERTIES));
        Logging.Levels.setLoggingLevels(getScopedMultiLineConfig(LOGGING_LEVELS));
        initIsolationBoundaryTag();
        initConfigLookup();
        setUpMTLSAuth();
        HandlerHelper.getInstance().initializeHandlerConsumerAndWriters();
    }

    public static void initLookupAndObjectPoolSettings() {
        HostLookup.initLookup();
        var objectPoolSettings = new ObjectPoolSettings();
        objectPoolSettings.setBufferSize(CommonConfig.ObjectPool.bufferSize.getAsInt());
        objectPoolSettings.setNumOfConsumers(CommonConfig.ObjectPool.numberOfConsumers.getAsInt());
        objectPoolSettings.setDetachWashEnable(CommonConfig.ObjectPool.detachedWashEnabled.getAsBoolean());
        Settings.getInstance()
                .setHostLookup(HostLookup::getHostLookup)
                .setConfigLookup(CommonConfig::getScopedConfigValue)
                .setUseJackson(CommonConfig.isJacksonEnabled())
                .setObjectPoolSettings(objectPoolSettings);
    }

    public static void initLookupAndObjectPoolSettings(Map<String, String> additionalHosts) {
        HostLookup.initLookup();
        HostLookup.addToLookup(additionalHosts);
        var objectPoolSettings = new ObjectPoolSettings();
        objectPoolSettings.setBufferSize(CommonConfig.ObjectPool.bufferSize.getAsInt());
        objectPoolSettings.setNumOfConsumers(CommonConfig.ObjectPool.numberOfConsumers.getAsInt());
        objectPoolSettings.setDetachWashEnable(CommonConfig.ObjectPool.detachedWashEnabled.getAsBoolean());
        Settings.getInstance()
                .setHostLookup(HostLookup::getHostLookup)
                .setConfigLookup(CommonConfig::getScopedConfigValue)
                .setUseJackson(CommonConfig.isJacksonEnabled())
                .setObjectPoolSettings(objectPoolSettings);
    }

    public static void initHostLookup() {
        HostLookup.initLookup();
        Settings.getInstance()
                .setHostLookup(HostLookup::getHostLookup);
    }

    public static void initHostLookup(Map<String, String> additionalHosts) {
        HostLookup.initLookup();
        HostLookup.addToLookup(additionalHosts);
        Settings.getInstance()
                .setHostLookup(HostLookup::getHostLookup);
    }

    public static void initConfigLookup() {
        Settings.getInstance()
                .setConfigLookup(CommonConfig::getScopedConfigValue);
    }

    public static void configureJsonSerializer() {
        Settings.getInstance()
                .setConfigLookup(CommonConfig::getScopedConfigValue)
                .setUseJackson(CommonConfig.isJacksonEnabled());
    }

    public static void initObjectPoolSettings() {
        var objectPoolSettings = new ObjectPoolSettings();
        objectPoolSettings.setBufferSize(CommonConfig.ObjectPool.bufferSize.getAsInt());
        objectPoolSettings.setNumOfConsumers(CommonConfig.ObjectPool.numberOfConsumers.getAsInt());
        objectPoolSettings.setDetachWashEnable(CommonConfig.ObjectPool.detachedWashEnabled.getAsBoolean());
        Settings.getInstance()
                .setObjectPoolSettings(objectPoolSettings);
    }

    public static void initMetrics() {
        MetricsProperties metricsProperties = new MetricsProperties.MetricsPropertiesBuilder()
                .withMetricsCollectionEnabled(CommonConfig.Metrics.metricsCollectionEnabled.getAsBoolean())
                .withMetricsSinkURI(CommonConfig.Metrics.metricsSinkURI.get())
                .withMetricsCollectionDuration(CommonConfig.Metrics.metricsCollectionDuration.getAsLong())
                .withMetricsThreadStatsToPrint(CommonConfig.Metrics.metricsThreadStatsToPrint.getAsInt())
                .withLogWriterWhitelistLabels(CommonConfig.Metrics.metricsWritersLogWhitelistLabels.get())
                .withMetricsWritersStdoutEnabled(CommonConfig.Metrics.metricsWritersStdoutEnabled.getAsBoolean())
                .withMetricsWritersPrometheusEnabled(CommonConfig.Metrics.metricsWritersPrometheusEnabled.getAsBoolean())
                .withMetricsWritersLogEnabled(CommonConfig.Metrics.metricsWritersLogEnabled.getAsBoolean())
                .build();

        Metrics.setupAndStart(metricsProperties);
    }

    public static void initDeadLetter() {
        Settings.getInstance()
                .setDefaultDeadLetterSink(CommonConfig.ConsumerFailureBehavior.deadLetterSinkUri.get());
    }

    public static void initIBMMQ() {
        Settings.getInstance()
                .setAuthentication(CommonConfig.FLEXIWMS_IBMMQ_AUTH_PARAM,
                        new BasicAuthentication(
                                CommonConfig.Hosts.IBMQ.getUserName.get(),
                                CommonConfig.Hosts.IBMQ.getPassword.get()
                        ));
    }

    public static void initConfigListener(final String file,
                                          final Map<String, Consumer<Object>> nodesMappedToCallbackUpdate) {
        final var configChangeObserver =
                new ConfigChangeObserver(file, nodesMappedToCallbackUpdate);
        FileObserverManager.getInstance().addFileChangeListener(configChangeObserver);
    }

    private static void initIsolationBoundaryTag() {
        Optional
                .ofNullable(EnvironmentUtils
                        .getSystemPropertyWithFallback(String.class, ISOLATION_BOUNDARY_TAG, null))
                .ifPresent(tag -> Settings.getInstance()
                        .setIsolationBoundaryTag(new IsolationBoundaryTag(ISOLATION_BOUNDARY_TAG, tag)));
    }

    private static void initStaticContextEntries() {
        final var additionalLogFields = EnvironmentUtils
                .getSystemPropertyWithFallback(String.class, LOG_STATIC_ENTRIES, "");

        if (Strings.isNullOrEmpty(additionalLogFields)) {
            return;
        }

        final var entries =
                Stream.of(additionalLogFields)
                        .flatMap(s -> Arrays.stream(s.split("[,;\\s]")))
                        .map(entry -> {
                            final var keyValue = entry.split(KEY_VALUE_SEPARATOR);
                            return Map.entry(keyValue[0], keyValue[1]);
                        })
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        LogSettings.getInstance().setStaticAdditionalEntries(entries);
    }
}
