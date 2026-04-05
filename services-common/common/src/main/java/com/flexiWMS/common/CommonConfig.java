package com.flexiwms.common;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.config.Configs;
import com.flexiwms.platform.infrastructure.exceptions.MissingConfigurationException;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.FailureBehavior;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.utils.ConfigUtil;
import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;
import com.flexiWMS.secretsmanager.SecretsManager;
import com.flexiWMS.secretsmanager.SecretsManagerSettings;
import com.flexiWMS.services.common.scm.SCM;
import com.flexiWMS.services.common.scm.SCMSettings;
import com.typesafe.config.Config;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CommonConfig {

    protected CommonConfig() {
    }

    public static final String NEW_LINE_CHARACTER = "\n";
    public static final String KEY_VALUE_SEPARATOR = "=";
    public static final String PATH_SEPARATOR = ".";
    public static final String FLEXIWMS_IBMMQ_AUTH_PARAM = "flexiwms-ibmmq-auth";

    private static Config config;
    private static final String CONFIG_STORE = "configStore";
    private static final String CCM2_CONFIG = "CCM2";
    private static final String LOCAL_CONFIG = "local";
    private static final String LOCAL_CONFIG_RESOURCE_NAME = "app.conf";
    private static final String CONFIG_DIRECTORY_LEVEL_DELIMITER = "configDirectoryLevelDelimiter";
    private static final String DEFAULT_CONFIG_DIRECTORY_LEVEL_DELIMITER = ".";

    private static final String FACILITY_NUMBER = "facility.facilityNum";
    private static final String FCID = "flexiwms.service.fcid";
    private static final String FACILITY_COUNTRY_CODE = "facility.facilityCountryCode";
    private static final String SUBCENTER_ID_CODE = "facility.subcenterIdCode";
    private static final String DISTRIBUTOR_ID_CODE = "facility.distributorIdCode";
    public static final String HEADERS_EXCLUSION_LIST = "headers.exclusion.list";
    public static final String TRACEABLE_HEADER_LIST = "headers.traceable.list";
    public static final String PROPERTIES_HEADER_LIST = "headers.properties.list";

    public static final String MTLS_AUTH = "mtls.auth.list";

    private static final String HANDLER_WRITER_CONFIGS = "handler.writer.configs";
    private static final String HANDLER_CONSUMER_CONFIGS = "handler.consumer.configs";

    private static final String FLEXIWMS_IBMMQ_URI = "hosts.ibmmq.flexiwms.host";
    private static final String FLEXIWMS_COSMOS_URI = "hosts.cosmos.flexiwms.host";
    private static final String FLEXIWMS_IBMMQ_USERNAME = "hosts.ibmmq.flexiwms.username";
    private static final String FLEXIWMS_IBMMQ_PASSWORD = "hosts.ibmmq.flexiwms.password";
    private static final String FLEXIWMS_SQL_URI = "hosts.sql.flexiwms.host";
    private static final String FLEXIWMS_SQL_READONLY_URI = "hosts.sql.readonly.flexiwms.host";
    private static final String FLEXIWMS_LOCAL_DATASTORE_URI = "hosts.sql.flexiwms.local.datastore";
    private static final String FLEXIWMS_AZURE_SQL_URI = "hosts.azure.sql.flexiwms.host";

    private static final String METRICS_SINK_URI = "metrics.writer.sink.uri";
    private static final String METRICS_COLLECTION_ENABLED = "metrics.collection.enabled";
    private static final String METRICS_COLLECTION_DURATION = "metrics.collection.duration";
    private static final String METRICS_WRITERS_PROMETHEUS_ENABLED = "metrics.writers.prometheus.enabled";
    private static final String METRICS_WRITERS_STDOUT_ENABLED = "metrics.writers.stdout.enabled";
    private static final String METRICS_WRITERS_LOG_ENABLED = "metrics.writers.log.enabled";
    private static final String METRICS_WRITERS_LOG_WHITELIST_LABELS = "metrics.writers.log.whitelist.labels";
    private static final String METRICS_THREADS_STATS_PRINT = "metrics.thread.stats.print";

    private static final String DEFAULT_ROOT_PATH = "/etc/secrets";
    private static final String SYSTEM_NAME = "flexiwms.service.systemName";
    private static final String SERVICE_NAME = "flexiwms.service.name";
    private static final String ENVIRONMENT = "environment";
    private static final String CCM_ENVIRONMENT_TYPE = "runtime.context.environmentType";

    private static final String WRITE_RETRY_POLICY = "write.retry.policy";
    private static final String WRITE_RETRY_MAX_ATTEMPTS = "write.retry.max.attempts";
    private static final String WRITE_RETRY_BACKOFF_DELAY = "write.retry.backoff.delay";
    private static final String WRITE_RETRY_BACKOFF_MAX_DELAY = "write.retry.backoff.max.delay";
    private static final String WRITE_RETRY_EXCEPTION_MSG_MAX = "write.retry.exception.message.max";
    private static final String WRITE_RETRY_TIMEOUT = "write.retry.timeunit";

    private static final String CONSUMER_FAILURE_BEHAVIOR = "failure.behavior";
    private static final String DEAD_LETTER_URI = "failure.deadletter.sink.uri";
    private static final String DEAD_LETTER_LOGGING_ENABLED = "failure.deadletter.logging.enabled";
    private static final String ARCHIVAL_SINK_URI = "archival.sink.uri";

    private static final String OBJECT_POOL_DETACHED_WASH_ENABLED = "objectPool.detachedWash.enabled";
    private static final String OBJECT_POOL_NUMBER_OF_CONSUMERS = "objectPool.numberOfConsumers";
    private static final String OBJECT_POOL_BUFFER_SIZE = "objectPool.bufferSize";
    private static final String JSON_JACKSON_ENABLED = "json.jackson.enabled";
    private static final String WRITE_MANY_ENABLED = "bulk.handler.write.many.enabled";

    static String APPLICATION_CONFIG_PATH;
    public static final String SECRETS_ROOT_PATH_PROPERTY;
    static Logger log = LogManager.getLogger(CommonConfig.class);
    private static final String SECRETSMANAGER_ENABLED;

    private static final String CCM2_DIRECTORY = "ccm.directory";
    private static final String CCM2_LOAD_ORDER = "ccm.loadOrder";

    private static final String FLEXIWMS_COMMON_DATA_DB_ENABLED = "facility.common.data.db.enabled";
    private static final String FLEXIWMS_COMMON_DATA_STORE_TYPE = "flexiwms.common.datastore.type";

    private static String SYSTEM_NAME_VALUE;
    private static String ENVIRONMENT_VALUE;
    private static String FCID_VALUE;
    private static String SERVICE_NAME_VALUE;

    static {
        SYSTEM_NAME_VALUE = EnvironmentUtils.getSystemPropertyWithFallback(String.class, SYSTEM_NAME, "");
        ENVIRONMENT_VALUE = EnvironmentUtils.getSystemPropertyWithFallback(String.class, ENVIRONMENT, "");
        FCID_VALUE = EnvironmentUtils.getSystemPropertyWithFallback(String.class, FCID, "");
        SERVICE_NAME_VALUE = EnvironmentUtils.getSystemPropertyWithFallback(String.class, SERVICE_NAME, "");

        SECRETS_ROOT_PATH_PROPERTY = "flexiwms." + SYSTEM_NAME_VALUE + ".secrets.path";
        SECRETSMANAGER_ENABLED = "flexiwms." + SYSTEM_NAME_VALUE + ".secrets.enabled";

        config = initConfig();
        APPLICATION_CONFIG_PATH = createApplicationConfigPath(SERVICE_NAME_VALUE);
    }

    static boolean isJacksonEnabled() {
        return getScopedConfigValue(JSON_JACKSON_ENABLED)
                .map(Boolean::parseBoolean)
                .orElse(true);
    }

    protected static String createApplicationConfigPath(final String applicationName) {
        final var path = new String[]{"flexiwms", SYSTEM_NAME_VALUE, ENVIRONMENT_VALUE, FCID_VALUE, applicationName};
        return String.join(PATH_SEPARATOR, path);
    }

    public static String getSecretsRootPath() {
        final var path = System.getProperty(SECRETS_ROOT_PATH_PROPERTY);
        return path == null ? DEFAULT_ROOT_PATH : path;
    }

    static SecretsManagerSettings.MultiSecretsManagerFileSettings getSecretsManagerSettings() {
        final var env = EnvironmentUtils
                .getSystemPropertyWithFallback(String.class, ENVIRONMENT, "dev");
        if (env == null) {
            throw new NonTransientException("Could not find the runtime environment");
        }

        final var secretsFile = String.format("%s_%s_%s_secrets.txt", CommonConfig.SYSTEM_NAME_VALUE, env, FCID_VALUE);
        return new SecretsManagerSettings.MultiSecretsManagerFileSettings(getSecretsRootPath(), secretsFile);
    }

    static SCMSettings getCCM2Settings() {
        final var directory = EnvironmentUtils.getSystemPropertyWithFallback(String.class, CCM2_DIRECTORY, "/etc/config");
        final var loadOrder = Arrays.stream(EnvironmentUtils
                        .getSystemPropertyWithFallback(String.class, CCM2_LOAD_ORDER, "")
                        .split(","))
                .map(String::trim)
                .collect(Collectors.toList());
        loadOrder.add(Environment.serviceName());
        return new SCMSettings(directory, loadOrder);
    }

    protected static Config initConfig() {
        final var builder = Configs.newBuilder()
                .withSystemEnvironment()
                .withSystemProperties();
        final var configStore = EnvironmentUtils
                .getSystemPropertyWithFallback(String.class, CONFIG_STORE, LOCAL_CONFIG);

        switch (configStore) {
            case CCM2_CONFIG:
                builder.withProperties(SCM.loadConfigs(getCCM2Settings()));
                break;
            case LOCAL_CONFIG:
                builder.withResource(LOCAL_CONFIG_RESOURCE_NAME);
                break;
            default:
                final var error = String.format("Unknown config store value=%s", configStore);
                log.error(error);
                throw new NonTransientException(error);
        }

        final boolean secretsManagerEnabled = EnvironmentUtils
                .getSystemPropertyWithFallback(Boolean.class, SECRETSMANAGER_ENABLED, false);
        if (secretsManagerEnabled) {
            final var fetchSecrets = SecretsManager.fetchSecrets(getSecretsManagerSettings());
            builder.withProperties(fetchSecrets);
        }

        return builder.build();
    }

    protected static void reloadWith(final String resourceFilePath) {
        config = Configs
                .newBuilder()
                .withResource(resourceFilePath)
                .withConfig(config)
                .build();
    }

    protected static Config reloadWithReturn(final String resourceFilePath) {
        return Configs
                .newBuilder()
                .withResource(resourceFilePath)
                .withConfig(config)
                .build();
    }

    protected static void reloadWith(final Properties properties) {
        config = Configs
                .newBuilder()
                .withProperties(properties)
                .withConfig(config)
                .build();
    }

    protected static void reloadWith(final SCMSettings settings) {
        config = Configs
                .newBuilder()
                .withProperties(SCM.loadConfigsForSpecifiedNode(settings))
                .withConfig(config)
                .build();
    }

    protected static void reloadWith(Config newConfig, String path) {
        if (APPLICATION_CONFIG_PATH.endsWith(".") || path == null) {
            newConfig.entrySet().forEach(x -> config = config.withValue(x.getKey(), x.getValue()));
        } else {
            var properties = new Properties();
            String pathToUpdate = APPLICATION_CONFIG_PATH + PATH_SEPARATOR + path;
            properties.put(pathToUpdate, newConfig.getValue(path));
            reloadWith(properties);
        }
    }

    protected static Config getConfigForService() {
        return config.getConfig(APPLICATION_CONFIG_PATH);
    }

    protected static Config getConfigForService(final String servicePath) {
        return config.getConfig(servicePath);
    }

    private static String logAndGetValue(final ConfigUtil.ConfigKeyValue keyValue) {
        log.trace("Using config path={} for key={}", keyValue::getKeyPath, keyValue::getKeyName);
        return keyValue.getValue();
    }

    public static Optional<String> getScopedConfigValue(final String configKey) {
        return ConfigUtil.getScopedConfigKeyValue(config, configKey)
                .map(CommonConfig::logAndGetValue);
    }

    public static Stream<String> getScopedMultiLineConfig(final String configKey) {
        final var configKeyLength = configKey.length();
        return ConfigUtil.getAllAsStream(config, configKey)
                .filter(entry -> entry.getKey().endsWith(configKey))
                .sorted((o1, o2) -> {
                    final var key1 = o1.getKey();
                    final var key2 = o2.getKey();
                    final var path1 = key1.substring(0, key1.length() - configKeyLength);
                    final var path2 = key2.substring(0, key2.length() - configKeyLength);
                    return path1.compareTo(path2);
                })
                .map(Map.Entry::getKey)
                .map(config::getString)
                .flatMap(value -> Arrays.stream(value.split(NEW_LINE_CHARACTER)));
    }

    public static class Environment {
        private Environment() {
        }

        private static final String PROD_PREFIX = "prod";

        public static String configDirectoryDelimiter() {
            return EnvironmentUtils.getSystemPropertyWithFallback(
                    String.class,
                    CONFIG_DIRECTORY_LEVEL_DELIMITER,
                    DEFAULT_CONFIG_DIRECTORY_LEVEL_DELIMITER
            );
        }

        public static String systemName() {
            return EnvironmentUtils.getSystemPropertyWithFallback(String.class, SYSTEM_NAME, "");
        }

        public static String environmentType() {
            return EnvironmentUtils.getSystemPropertyWithFallback(String.class, CCM_ENVIRONMENT_TYPE, "");
        }

        public static String fcid() {
            return EnvironmentUtils.getSystemPropertyWithFallback(String.class, FCID, "");
        }

        public static String serviceName() {
            return EnvironmentUtils.getSystemPropertyWithFallback(String.class, SERVICE_NAME, "");
        }

        public static boolean isProd() {
            return environmentType().startsWith(PROD_PREFIX);
        }
    }

    public static class Hosts {
        private Hosts() {
        }

        public static class Kafka {
            private Kafka() {
            }

            private static String getKafkaHostFor(String system) {
                final var clusterConfig = "hosts.kafka." + system + ".cluster";
                final var cluster = getScopedConfigValue(clusterConfig);
                final var broker = cluster.flatMap(c -> {
                    final var brokerConfig = "hosts.kafka." + system + "." + c;
                    return getScopedConfigValue(brokerConfig);
                });

                if (broker.isPresent()) {
                    log.debug("Connecting to the {} kafka cluster for {}", cluster::get, () -> system);
                    return broker.get();
                }

                throw new NonTransientException(
                        String.format("Could not find a kafka system and broker mapping for %s", system)
                );
            }

            public static final Supplier<String> flexiwms =
                    () -> getKafkaHostFor("flexiwms");

            public static final Supplier<String> atlas =
                    () -> getKafkaHostFor("atlas");

            public static final Supplier<String> thor =
                    () -> getKafkaHostFor("thor");

            public static final Supplier<String> transportation =
                    () -> getKafkaHostFor("transportation");

            public static final Supplier<String> packsize =
                    () -> getKafkaHostFor("packsize");

            public static final Supplier<String> i2n =
                    () -> getKafkaHostFor("i2n");

            public static final Supplier<String> alert =
                    () -> getKafkaHostFor("alert");

            public static final Supplier<String> ei =
                    () -> getKafkaHostFor("ei");

            public static final Supplier<String> gif =
                    () -> getKafkaHostFor("gif");
        }

        public static class IBMQ {
            private IBMQ() {
            }

            public static final Supplier<String> flexiwms =
                    () -> getScopedConfigValue(FLEXIWMS_IBMMQ_URI)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_IBMMQ_URI));

            public static final Supplier<String> getUserName =
                    () -> getScopedConfigValue(FLEXIWMS_IBMMQ_USERNAME)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_IBMMQ_USERNAME));

            public static final Supplier<String> getPassword =
                    () -> getScopedConfigValue(FLEXIWMS_IBMMQ_PASSWORD)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_IBMMQ_PASSWORD));
        }

        public static class Cosmos {
            private Cosmos() {
            }

            public static final Supplier<String> flexiwms =
                    () -> getScopedConfigValue(FLEXIWMS_COSMOS_URI)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_COSMOS_URI));
        }

        public static class Sql {
            private Sql() {
            }

            public static final Supplier<String> flexiwms =
                    () -> getScopedConfigValue(FLEXIWMS_SQL_URI)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_SQL_URI));

            public static final Supplier<String> flexiwmsLocalDatastore =
                    () -> getScopedConfigValue(FLEXIWMS_LOCAL_DATASTORE_URI)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_LOCAL_DATASTORE_URI));
        }

        public static class SqlReadOnly {
            private SqlReadOnly() {
            }

            public static final Supplier<String> flexiwms =
                    () -> getScopedConfigValue(FLEXIWMS_SQL_READONLY_URI)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_SQL_READONLY_URI));
        }

        public static class AzureSql {
            private AzureSql() {
            }

            public static final Supplier<String> flexiwms =
                    () -> getScopedConfigValue(FLEXIWMS_AZURE_SQL_URI)
                            .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_AZURE_SQL_URI));
        }
    }

    public static class FlexiWMSCommonDataStore {
        private FlexiWMSCommonDataStore() {
        }

        public static final String FACILITY_COMMON_DATA_DB_ENABLED = "facility.common.data.db.enabled";

        public static final BooleanSupplier dbEnabled =
                () -> getScopedConfigValue(FACILITY_COMMON_DATA_DB_ENABLED)
                        .map(Boolean::parseBoolean)
                        .orElse(false);

        private static final String FLEXIWMS_COMMON_DATA_STORE_TYPE = "flexiwms.common.datastore.type";

        public static final Supplier<String> dataStoreType =
                () -> getScopedConfigValue(FLEXIWMS_COMMON_DATA_STORE_TYPE)
                        .orElseThrow(() -> new MissingConfigurationException(FLEXIWMS_COMMON_DATA_STORE_TYPE));
    }

    public static class Site {
        private Site() {
        }

        public static final Supplier<Optional<String>> facilityNum =
                () -> getScopedConfigValue(FACILITY_NUMBER);

        public static final Supplier<Optional<String>> facilityCountryCode =
                () -> getScopedConfigValue(FACILITY_COUNTRY_CODE);

        public static final Supplier<Optional<String>> subcenterIdCode =
                () -> getScopedConfigValue(SUBCENTER_ID_CODE);

        public static final Supplier<Optional<String>> distributorIdCode =
                () -> getScopedConfigValue(DISTRIBUTOR_ID_CODE);

        public static final Supplier<List<String>> excludedHeaders =
                () -> getScopedMultiLineConfig(HEADERS_EXCLUSION_LIST).toList();

        public static final Supplier<List<String>> traceableHeaders =
                () -> getScopedMultiLineConfig(TRACEABLE_HEADER_LIST).toList();

        public static final Supplier<List<String>> propertiesHeaders =
                () -> getScopedMultiLineConfig(PROPERTIES_HEADER_LIST).toList();
    }

    public static class ArchivalConfig {
        public static final Supplier<String> archivalSinkUri =
                () -> getScopedConfigValue(ARCHIVAL_SINK_URI).orElse(null);
    }

    public static class ConsumerFailureBehavior {
        private ConsumerFailureBehavior() {
        }

        public static final Supplier<String> deadLetterSinkUri =
                () -> getScopedConfigValue(DEAD_LETTER_URI).orElse(null);

        private static final Supplier<String> failureBehaviorPolicy =
                () -> getScopedConfigValue(CONSUMER_FAILURE_BEHAVIOR)
                        .map(String::toLowerCase)
                        .orElse("dead-letter");

        private static final BooleanSupplier deadLetterLoggingEnabled =
                () -> getScopedConfigValue(DEAD_LETTER_LOGGING_ENABLED)
                        .map(Boolean::parseBoolean)
                        .orElse(true);

        public static FailureBehavior getFailureBehavior() {
            switch (failureBehaviorPolicy.get()) {
                case "cancel":
                    return FailureBehavior.CANCEL;
                case "block":
                    return FailureBehavior.BLOCK;
                case "rethrow":
                    return FailureBehavior.RETHROW;
                case "log-and-continue":
                    return FailureBehavior.LOG_AND_CONTINUE;
                case "dead-letter":
                default:
                    final var uri = deadLetterSinkUri.get();
                    if (uri == null) {
                        log.warn("dead letter sink uri undefined, defaulting to BLOCK");
                        return FailureBehavior.BLOCK;
                    }
                    return new FailureBehavior.DeadLetter(
                            ResourceFactory.parse(uri),
                            deadLetterLoggingEnabled.getAsBoolean()
                    );
            }
        }
    }

    public static class Handlers {
        private Handlers() {
        }

        public static final Supplier<Optional<String>> handlerWriterConfigs =
                () -> getScopedConfigValue(HANDLER_WRITER_CONFIGS);

        public static final Supplier<Optional<String>> handlerConsumerConfigs =
                () -> getScopedConfigValue(HANDLER_CONSUMER_CONFIGS);
    }

    public static class MTLS {
        private MTLS() {
        }

        public static final Supplier<Optional<String>> mtlsConfigs =
                () -> getScopedConfigValue(MTLS_AUTH);
    }

    public static class WriteRetry {
        private WriteRetry() {
        }

        private static final Supplier<String> retryType =
                () -> getScopedConfigValue(WRITE_RETRY_POLICY)
                        .map(String::toLowerCase)
                        .orElse("finite");

        private static final IntSupplier retryMaxAttempts =
                () -> getScopedConfigValue(WRITE_RETRY_MAX_ATTEMPTS)
                        .map(Integer::parseInt)
                        .orElse(3);

        private static final Supplier<String> retryTimeUnit =
                () -> getScopedConfigValue(WRITE_RETRY_TIMEOUT)
                        .map(String::toUpperCase)
                        .orElse("SECONDS");

        private static final IntSupplier retryBackoffDelay =
                () -> getScopedConfigValue(WRITE_RETRY_BACKOFF_DELAY)
                        .map(Integer::parseInt)
                        .orElse(1);

        private static final IntSupplier retryBackoffMaxDelay =
                () -> getScopedConfigValue(WRITE_RETRY_BACKOFF_MAX_DELAY)
                        .map(Integer::parseInt)
                        .orElse(30);

        private static final Supplier<RetryPolicy.Backoff> backoff =
                () -> new RetryPolicy.ExponentialBackoff(
                        retryBackoffDelay.getAsInt(),
                        retryBackoffMaxDelay.getAsInt(),
                        ChronoUnit.valueOf(retryTimeUnit.get())
                );

        private static final IntSupplier exceptionMessageMax =
                () -> getScopedConfigValue(WRITE_RETRY_EXCEPTION_MSG_MAX)
                        .map(Integer::parseInt)
                        .orElse(2000);

        public static final Supplier<RetryPolicy> retryPolicy =
                () -> {
                    switch (retryType.get()) {
                        case "none":
                            return RetryPolicy.NONE;
                        case "infinite":
                            return new RetryPolicy.InfiniteRetry(backoff.get())
                                    .setExceptionMessageLengthLimit(exceptionMessageMax.getAsInt());
                        case "finite":
                        default:
                            return new RetryPolicy.FiniteRetry(backoff.get(), retryMaxAttempts.getAsInt())
                                    .setExceptionMessageLengthLimit(exceptionMessageMax.getAsInt());
                    }
                };
    }

    public static class Metrics {
        private Metrics() {
        }

        public static final Supplier<String> metricsSinkURI =
                () -> getScopedConfigValue(METRICS_SINK_URI).orElse(null);

        public static final BooleanSupplier metricsCollectionEnabled =
                () -> getScopedConfigValue(METRICS_COLLECTION_ENABLED)
                        .map(Boolean::parseBoolean)
                        .orElse(true);

        public static final LongSupplier metricsCollectionDuration =
                () -> getScopedConfigValue(METRICS_COLLECTION_DURATION)
                        .map(Long::parseLong)
                        .orElse(10000L);

        public static final BooleanSupplier metricsWritersPrometheusEnabled =
                () -> getScopedConfigValue(METRICS_WRITERS_PROMETHEUS_ENABLED)
                        .map(Boolean::parseBoolean)
                        .orElse(false);

        public static final BooleanSupplier metricsWritersStdoutEnabled =
                () -> getScopedConfigValue(METRICS_WRITERS_STDOUT_ENABLED)
                        .map(Boolean::parseBoolean)
                        .orElse(false);

        public static final BooleanSupplier metricsWritersLogEnabled =
                () -> getScopedConfigValue(METRICS_WRITERS_LOG_ENABLED)
                        .map(Boolean::parseBoolean)
                        .orElse(false);

        public static final Supplier<Set<String>> metricsWritersLogWhitelistLabels =
                () -> getScopedConfigValue(METRICS_WRITERS_LOG_WHITELIST_LABELS)
                        .map(x -> Arrays.stream(x.split(NEW_LINE_CHARACTER))
                                .filter(s -> !Strings.isNullOrEmpty(s))
                                .map(String::trim)
                                .map(String::toLowerCase)
                                .collect(Collectors.toSet()))
                        .orElse(Set.of());

        public static final IntSupplier metricsThreadStatsToPrint =
                () -> getScopedConfigValue(METRICS_THREADS_STATS_PRINT)
                        .map(Integer::parseInt)
                        .orElse(2);
    }

    public static class ObjectPool {
        private ObjectPool() {
        }

        public static final BooleanSupplier detachedWashEnabled =
                () -> getScopedConfigValue(OBJECT_POOL_DETACHED_WASH_ENABLED)
                        .map(Boolean::parseBoolean)
                        .orElse(false);

        public static final IntSupplier bufferSize =
                () -> getScopedConfigValue(OBJECT_POOL_BUFFER_SIZE)
                        .map(Integer::parseInt)
                        .orElse(1024);

        public static final IntSupplier numberOfConsumers =
                () -> getScopedConfigValue(OBJECT_POOL_NUMBER_OF_CONSUMERS)
                        .map(Integer::parseInt)
                        .orElse(5);
    }

    public static boolean isWriteManyEnabled() {
        return getScopedConfigValue(WRITE_MANY_ENABLED)
                .map(Boolean::parseBoolean)
                .orElse(false);
    }

    protected static Config getConfig() {
        return config;
    }

    protected static String getEnvironment() {
        return ENVIRONMENT_VALUE;
    }
}
