package com.flexiwms.platform.infrastructure.persistence.resources.sql;


import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import com.flexiwms.platform.infrastructure.persistence.resources.SQLFactory;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.DebeziumConfig;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.KafkaBackingStore;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import com.zaxxer.hikari.HikariConfig;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.google.common.base.Preconditions.checkArgument;

public final class SQLDefinition extends ConsumableResourceDefinition {

    public static final String SCHEME = "sql";
    private static final int MAXIMUM_POOL_SIZE = 6;

    static {
        ResourceRegistry.registerOperation(SQLDefinition.class, SQLOperations::new);
    }

    private final HikariConfig hikariConfig;
    private final Properties connectionProperties;
    private final String uri;
    private final String tableName;
    private final String identifier;
    private final String queryType;
    private final String delimiter;
    private final String whereClause;
    private final String orderByColumn;
    private final boolean orderByDescending;
    private final int writeManyBatchSize;
    private boolean isBatch;
    private final String dbType;
    private final boolean useObjectMapper;

    private final String startFrom;
    private final String timeField;
    private boolean offsetResetRequired = false;
    private final DebeziumConfig debeziumConfig;
    private final boolean consume;
    private final String primaryKey;
    private final boolean supportDeletions;
    private final boolean isPooledResponse;

    private static final String HIKARI_PREFIX = "hikari_";

    private SQLDefinition(final Properties connectionProperties,
                          final String identifier,
                          final String uri,
                          final String tableName,
                          final String queryType,
                          final boolean isBatch,
                          final String delimiter,
                          final String whereClause,
                          final String orderByColumn,
                          final boolean orderByDescending,
                          final int writeManyBatchSize,
                          final String dbType,
                          final boolean useObjectMapper,
                          Boolean consumeAsync,
                          boolean isArchivalEnabled,
                          String archivalSink,
                          DebeziumConfig debeziumConfig,
                          String startFrom,
                          String timeField,
                          String primaryKey,
                          boolean supportDeletions,
                          boolean consume,
                          boolean isPooledResponse) {
        super(consumeAsync, isArchivalEnabled, archivalSink);
        if (consume) {
            debeziumConfig.validate();
            checkArgument(Strings.isNullOrEmpty(startFrom) || !Strings.isNullOrEmpty(timeField),
                    "timeField value is mandatory if startFrom is provided");
            checkArgument(!Strings.isNullOrEmpty(primaryKey),
                    "primaryKey value is mandatory for consume operation");
            this.offsetResetRequired = !Strings.isNullOrEmpty(startFrom);
        }

        this.hikariConfig = new HikariConfig(connectionProperties);
        this.connectionProperties = connectionProperties;

        Pattern userNamePattern = Pattern.compile("user=(.*?);");
        Matcher userNameMatcher = userNamePattern.matcher(hikariConfig.getJdbcUrl());
        if (userNameMatcher.find()) {
            connectionProperties.putIfAbsent("userName", userNameMatcher.group(1));
        }

        Pattern databaseNamePattern = Pattern.compile("database=(.*?);");
        Matcher databaseNameMatcher = databaseNamePattern.matcher(hikariConfig.getJdbcUrl());
        if (databaseNameMatcher.find()) {
            connectionProperties.putIfAbsent("databaseName", databaseNameMatcher.group(1));
        }

        this.identifier = identifier;
        this.uri = uri;
        this.tableName = tableName;
        this.queryType = queryType;
        this.isBatch = isBatch;
        this.delimiter = delimiter;
        this.whereClause = whereClause;
        this.orderByColumn = orderByColumn;
        this.orderByDescending = orderByDescending;
        this.writeManyBatchSize = writeManyBatchSize;
        this.dbType = dbType;
        this.useObjectMapper = useObjectMapper;
        this.startFrom = startFrom;
        this.timeField = timeField;
        this.primaryKey = primaryKey;
        this.supportDeletions = supportDeletions;
        this.debeziumConfig = debeziumConfig;
        this.consume = consume;
        this.isPooledResponse = isPooledResponse;
    }

    public static ResourceDefinition parse(String uri) throws URISyntaxException {
        final var validUri = new URI(uri);
        final var proxyHostName = validUri.getHost();
        final var jdbcUrl = Settings.getInstance().getHostLookup(proxyHostName);

        final var parameters = ResourceUtil.extractParametersRetainingCaseForGivenPrefix(
                uri, Collections.singleton(HIKARI_PREFIX));

        final var dbType = Optional.ofNullable(parameters.remove("dbtype"))
                .map(String::new)
                .orElse(SQLFactory.SQLSERVER);

        if (!SQLFactory.getSupportedOperations().contains(dbType)) {
            throw new URISyntaxException(uri,
                    "Unsupported db type! supported values are " + SQLFactory.getSupportedOperations());
        }

        final var queryType = Optional.ofNullable(parameters.remove("querytype"))
                .map(String::new)
                .orElse("");
        final var tableName = Optional.ofNullable(parameters.remove("tablename"))
                .map(String::new)
                .orElse(null);
        final var isBatch = Optional.ofNullable(parameters.remove("isbatch"))
                .map(Boolean::parseBoolean)
                .orElse(false);
        final var delimiter = Optional.ofNullable(parameters.remove("delimiter"))
                .map(String::new)
                .orElse("");
        final var whereClause = Optional.ofNullable(parameters.remove("where"))
                .map(String::new)
                .orElse(null);
        final var orderByColumn = Optional.ofNullable(parameters.remove("orderby"))
                .map(String::new)
                .orElse(null);
        final var orderByDescending = Optional.ofNullable(parameters.remove("orderbydescending"))
                .map(Boolean::parseBoolean)
                .orElse(false);
        final var useObjectMapper = Optional.ofNullable(parameters.remove("useobjectmapper"))
                .map(Boolean::parseBoolean)
                .orElse(true);
        final var writeManyBatchSize = Optional.ofNullable(parameters.remove("writemanybatchsize"))
                .map(Integer::parseInt)
                .orElse(500);
        final var primaryKey = Optional.ofNullable(parameters.remove("primarykey"))
                .orElse(null);
        final var isPooledResponse = Optional.ofNullable(parameters.remove("ispooledresponse"))
                .map(Boolean::parseBoolean)
                .orElse(false);

        final var consume = Optional.ofNullable(parameters.remove("consume"))
                .map(Boolean::parseBoolean)
                .orElse(false)
                && dbType.equalsIgnoreCase(SQLFactory.SQLSERVER);

        boolean consumeAsync = true;
        CheckpointBehavior checkpointBehavior = CheckpointBehavior.AUTO;
        int checkpointFrequency = 1000;
        String selector = null;
        String startFrom = null;
        String timeField = null;
        String archivalSink = null;
        boolean supportDeletions = false;
        boolean isArchivalEnabled = false;
        DebeziumConfig debeziumProperties = null;

        if (consume) {
            consumeAsync = Optional.ofNullable(parameters.remove("consumeasync"))
                    .map(Boolean::parseBoolean)
                    .orElse(true);
            isArchivalEnabled = Optional.ofNullable(parameters.remove("archivemessage"))
                    .map(Boolean::parseBoolean)
                    .orElse(false);
            archivalSink = Optional.ofNullable(parameters.remove("archivalsink"))
                    .orElse(null);
            checkpointBehavior = Optional.ofNullable(parameters.remove("checkpointbehavior"))
                    .map(String::toUpperCase)
                    .map(CheckpointBehavior::valueOf)
                    .orElse(CheckpointBehavior.AUTO);
            checkpointFrequency = Optional.ofNullable(parameters.remove("checkpointfrequency"))
                    .map(Integer::parseInt)
                    .orElse(1000);
            selector = Optional.ofNullable(parameters.remove("selector"))
                    .orElse(null);
            startFrom = Optional.ofNullable(parameters.remove("startfrom"))
                    .orElse(null);
            timeField = Optional.ofNullable(parameters.remove("timefield"))
                    .orElse(null);
            supportDeletions = Optional.ofNullable(parameters.remove("supportdeletions"))
                    .map(Boolean::parseBoolean)
                    .orElse(false);
            debeziumProperties = new DebeziumConfig(jdbcUrl, tableName, parameters);
        }

        final var hikariConfigProperties = extractAllHikariProperties(parameters);
        hikariConfigProperties.setProperty("jdbcUrl", jdbcUrl);
        hikariConfigProperties.putIfAbsent("maximumPoolSize", MAXIMUM_POOL_SIZE);

        final var sqlDefinition = new SQLDefinition(
                hikariConfigProperties,
                proxyHostName,
                uri,
                tableName,
                queryType,
                isBatch,
                delimiter,
                whereClause,
                orderByColumn,
                orderByDescending,
                writeManyBatchSize,
                dbType,
                useObjectMapper,
                consumeAsync,
                isArchivalEnabled,
                archivalSink,
                debeziumProperties,
                startFrom,
                timeField,
                primaryKey,
                supportDeletions,
                consume,
                isPooledResponse);

        sqlDefinition.setCheckpointBehavior(checkpointBehavior);
        sqlDefinition.setCheckpointFrequency(checkpointFrequency);
        sqlDefinition.setSelector(selector);

        return sqlDefinition;
    }

    private static Properties extractAllHikariProperties(Map<String, String> parameters) {
        var hikariParameters = parameters
                .entrySet()
                .stream()
                .filter(x -> x.getKey().startsWith(HIKARI_PREFIX))
                .collect(Collectors.toMap(
                        entry -> entry.getKey().replace(HIKARI_PREFIX, ""),
                        Map.Entry::getValue));

        var hikariProperties = new Properties();
        hikariProperties.putAll(hikariParameters);

        return hikariProperties;
    }

    @Override
    public String getIdentifier() {
        return identifier;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    @Override
    public String getScheme() {
        return SCHEME;
    }

    @Override
    public String getUri() {
        return uri;
    }

    public HikariConfig getHikariConfig() {
        return hikariConfig;
    }

    Properties getConnectionProperties() {
        return connectionProperties;
    }

    public String getQueryType() {
        return queryType;
    }

    public boolean isBatch() {
        return isBatch;
    }

    public void setBatch(boolean batch) {
        this.isBatch = batch;
    }

    public String getDelimiter() {
        return delimiter;
    }

    public String getTableName() {
        return tableName;
    }

    public String getWhereClause() {
        return whereClause;
    }

    public String getOrderByColumn() {
        return orderByColumn;
    }

    public boolean isOrderByDescending() {
        return orderByDescending;
    }

    public boolean useObjectMapper() {
        return useObjectMapper;
    }

    public int getWriteManyBatchSize() {
        return writeManyBatchSize;
    }

    public String getDbType() {
        return dbType;
    }

    public String getStartFrom() {
        return startFrom;
    }

    public String getTimeField() {
        return timeField;
    }

    public String getPrimaryKey() {
        return primaryKey;
    }

    public boolean supportDeletions() {
        return supportDeletions;
    }

    public boolean offsetResetRequired() {
        return offsetResetRequired;
    }

    public DebeziumConfig getDebeziumConfig() {
        return debeziumConfig;
    }

    public boolean consume() {
        return consume;
    }

    public boolean isPooledResponse() {
        return isPooledResponse;
    }

    public SQLDefinition withKafkaAsDebeziumBackingStore(KafkaBackingStore kafkaBackingStore) {
        this.debeziumConfig.setKafkaAsBackingStore(kafkaBackingStore);
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        SQLDefinition that = (SQLDefinition) o;
        return orderByDescending == that.orderByDescending
                && writeManyBatchSize == that.writeManyBatchSize
                && isBatch == that.isBatch
                && useObjectMapper == that.useObjectMapper
                && offsetResetRequired == that.offsetResetRequired
                && consume == that.consume
                && supportDeletions == that.supportDeletions
                && isPooledResponse == that.isPooledResponse
                && Objects.equals(hikariConfig, that.hikariConfig)
                && Objects.equals(uri, that.uri)
                && Objects.equals(tableName, that.tableName)
                && Objects.equals(identifier, that.identifier)
                && Objects.equals(queryType, that.queryType)
                && Objects.equals(delimiter, that.delimiter)
                && Objects.equals(whereClause, that.whereClause)
                && Objects.equals(orderByColumn, that.orderByColumn)
                && Objects.equals(dbType, that.dbType)
                && Objects.equals(startFrom, that.startFrom)
                && Objects.equals(timeField, that.timeField)
                && Objects.equals(debeziumConfig, that.debeziumConfig)
                && Objects.equals(primaryKey, that.primaryKey)
                && Objects.equals(connectionProperties, that.connectionProperties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                super.hashCode(),
                hikariConfig,
                uri,
                tableName,
                identifier,
                queryType,
                delimiter,
                whereClause,
                orderByColumn,
                orderByDescending,
                writeManyBatchSize,
                isBatch,
                dbType,
                useObjectMapper,
                startFrom,
                timeField,
                offsetResetRequired,
                debeziumConfig,
                consume,
                primaryKey,
                supportDeletions,
                isPooledResponse,
                connectionProperties);
    }
}
