package com.flexiwms.common;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public class HostLookup {

    private HostLookup() {}

    private static final String WMS_KAFKA = "wms-kafka";
    private static final String LOCAL_KAFKA = "local-kafka";
    private static final String THOR_KAFKA = "thor-kafka";
    private static final String TRANSPORTATION_KAFKA = "transportation-kafka";
    private static final String PACKSIZE_KAFKA = "packsize-kafka";
    private static final String FlexiWMS_KAFKA = "FlexiWMS-kafka";
    private static final String FlexiWMS_IBMMQ = "FlexiWMS-ibmmq";
    private static final String FlexiWMS_COSMOS = "FlexiWMS-cosmos";
    private static final String FlexiWMS_SQL = "FlexiWMS-sql";
    private static final String FlexiWMS_SQL_READONLY = "FlexiWMS-sql-readonly";
    private static final String FlexiWMS_LOCAL_DATASTORE = "FlexiWMS-local-datastore";
    private static final String ALERT_KAFKA = "alert-kafka";
    private static final String EI_KAFKA = "ei-kafka";
    private static final String GIF_KAFKA = "gif-kafka";
    private static final String I2N_KAFKA = "i2n-kafka";
    private static final String FlexiWMS_AZURE_SQL = "FlexiWMS-azure-sql";

    private static final Map<String, Supplier<String>> lookup = new HashMap<>();

    public static Optional<String> getHostLookup(String host) {
        if (lookup.containsKey(host)) {
            return Optional.ofNullable(lookup.get(host).get());
        }
        return Optional.empty();
    }

    public static void initLookup() {
        lookup.put(WMS_KAFKA, CommonConfig.Hosts.Kafka.flexiwms);
        lookup.put(LOCAL_KAFKA, () -> "localHost:9092");
        lookup.put(FlexiWMS_KAFKA, CommonConfig.Hosts.Kafka.flexiwms);
        lookup.put(THOR_KAFKA, CommonConfig.Hosts.Kafka.thor);
        lookup.put(TRANSPORTATION_KAFKA, CommonConfig.Hosts.Kafka.transportation);
        lookup.put(PACKSIZE_KAFKA, CommonConfig.Hosts.Kafka.packsize);
        lookup.put(I2N_KAFKA, CommonConfig.Hosts.Kafka.i2n);
        lookup.put(FlexiWMS_IBMMQ, CommonConfig.Hosts.IBMQ.flexiwms);
        lookup.put(FlexiWMS_COSMOS, CommonConfig.Hosts.Cosmos.flexiwms);
        lookup.put(FlexiWMS_SQL, CommonConfig.Hosts.Sql.flexiwms);
        lookup.put(FlexiWMS_LOCAL_DATASTORE, CommonConfig.Hosts.Sql.flexiwmsLocalDatastore);
        lookup.put(ALERT_KAFKA, CommonConfig.Hosts.Kafka.alert);
        lookup.put(EI_KAFKA, CommonConfig.Hosts.Kafka.ei);
        lookup.put(GIF_KAFKA, CommonConfig.Hosts.Kafka.gif);
        lookup.put(FlexiWMS_AZURE_SQL, CommonConfig.Hosts.AzureSql.flexiwms);
        lookup.put(FlexiWMS_SQL_READONLY, CommonConfig.Hosts.SqlReadOnly.flexiwms);
    }

    public static void addToLookup(Map<String, String> toAdd) {
        toAdd.forEach((String host, String val) ->
                lookup.put(host, () -> val));
    }
}
