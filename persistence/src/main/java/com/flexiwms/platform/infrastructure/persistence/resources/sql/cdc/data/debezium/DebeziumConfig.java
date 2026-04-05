package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.flexiwms.platform.infrastructure.persistence.resources.sql.mssql.JdbcUrlParser;
import io.debezium.connector.sqlserver.SqlServerConnector;
import org.apache.kafka.connect.json.JsonConverter;

import java.net.URISyntaxException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

import static com.google.common.base.Preconditions.checkArgument;

public class DebeziumConfig {

    public static final String DEB_TOPIC_PREFIX_KEY = "topic.prefix";
    public static final String DEB_DATABASE_NAME_KEY = "database.names";
    public static final String DEB_TOPIC_PREFIX_VALUE = "flexiwms";
    public static final String DEB_SERVER_ID = "database.server.id";
    public static final String FALSE = "false";

    private Properties properties;

    public DebeziumConfig(String jdbcUrl, String table, Map<String, String> properties) throws URISyntaxException {

        final var jdbcProperties = JdbcUrlParser.parse(jdbcUrl);
        final var db = jdbcProperties.get("database");
        final var user = jdbcProperties.get("user");
        final var pd = jdbcProperties.get("password");
        final var encrypt = Optional.ofNullable(jdbcProperties.get("encrypt")).orElse(FALSE);
        final var trustServerCertificate = Optional.ofNullable(jdbcProperties.get("trustservercertificate")).orElse(FALSE);
        final var host = jdbcProperties.get(JdbcUrlParser.HOST);
        final var port = jdbcProperties.get(JdbcUrlParser.PORT);
        final var cdcIdentifier = String.format("%s_%s_%s", host, db, table);

        Properties debezium = new Properties();

        debezium.setProperty("name", cdcIdentifier);
        debezium.setProperty(DEB_TOPIC_PREFIX_KEY, DEB_TOPIC_PREFIX_VALUE);
        debezium.setProperty("database.hostname", host);
        debezium.setProperty("database.user", user);
        debezium.setProperty("database.password", pd);
        debezium.setProperty("database.port", port);
        debezium.setProperty(DEB_DATABASE_NAME_KEY, db);
        debezium.setProperty("offset.storage", "org.apache.kafka.connect.storage.FileOffsetBackingStore");
        debezium.setProperty("table.include.list", table);
        debezium.setProperty(DEB_SERVER_ID, cdcIdentifier);
        debezium.setProperty("connector.class", SqlServerConnector.class.getName());
        debezium.setProperty("snapshot.mode", "schema_only");
        debezium.setProperty("schema.history.internal", "io.debezium.storage.file.history.FileSchemaHistory");
        debezium.setProperty("key.converter.schemas.enabled", FALSE);
        debezium.setProperty("value.converter.schemas.enabled", FALSE);
        debezium.setProperty("database.encrypt", encrypt);
        debezium.setProperty("database.trustServerCertificate", trustServerCertificate);
        debezium.setProperty("key.converter", JsonConverter.class.getName());
        debezium.setProperty("value.converter", JsonConverter.class.getName());
        debezium.setProperty("time.precision.mode", "connect");
        debezium.setProperty("max.batch.size", "512");

        debezium.putAll(properties);
        this.properties = debezium;
    }

    public Properties getProperties() {
        return properties;
    }

    public void validate() {
        Objects.requireNonNull(this.properties, "Debezium properties are null!");

        checkArgument(this.properties.containsKey(DEB_DATABASE_NAME_KEY)
                        || this.properties.containsKey("database.dbname"),
                "Database values not supported here, will be used as part of jdbc url");

        checkArgument(this.properties.containsKey("table.include.list"),
                "Table list is not supported, use tablename");
    }

    public void setKafkaAsBackingStore(KafkaBackingStore kafkaBackingStore) {
        this.properties.putAll(kafkaBackingStore.getKafkaBackingStoreProperties());
    }
}
