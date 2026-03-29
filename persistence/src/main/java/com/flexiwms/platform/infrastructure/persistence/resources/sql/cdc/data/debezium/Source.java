package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Source {

    private String version;
    private String connector;
    private String name;
    private String snapshot;
    private String db;
    private String sequence;
    private String schema;
    private String table;

    @JsonProperty("ts_ms")
    private Long tsMs;

    @JsonProperty("change_lsn")
    private String changeLsn;

    @JsonProperty("commit_lsn")
    private String commitLsn;

    @JsonProperty("event_serial_no")
    private Integer eventSerialNo;

    public String getVersion() {
        return version;
    }

    public String getConnector() {
        return connector;
    }

    public String getName() {
        return name;
    }

    public Long getTsMs() {
        return tsMs;
    }

    public String getSnapshot() {
        return snapshot;
    }

    public String getDb() {
        return db;
    }

    public String getSequence() {
        return sequence;
    }

    public String getSchema() {
        return schema;
    }

    public String getTable() {
        return table;
    }

    public String getChangeLsn() {
        return changeLsn;
    }

    public String getCommitLsn() {
        return commitLsn;
    }

    public Integer getEventSerialNo() {
        return eventSerialNo;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public void setConnector(String connector) {
        this.connector = connector;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setTsMs(Long tsMs) {
        this.tsMs = tsMs;
    }

    public void setSnapshot(String snapshot) {
        this.snapshot = snapshot;
    }

    public void setDb(String db) {
        this.db = db;
    }

    public void setSequence(String sequence) {
        this.sequence = sequence;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public void setChangeLsn(String changeLsn) {
        this.changeLsn = changeLsn;
    }

    public void setCommitLsn(String commitLsn) {
        this.commitLsn = commitLsn;
    }

    public void setEventSerialNo(Integer eventSerialNo) {
        this.eventSerialNo = eventSerialNo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Source source = (Source) o;
        return Objects.equals(version, source.version) &&
                Objects.equals(connector, source.connector) &&
                Objects.equals(name, source.name) &&
                Objects.equals(tsMs, source.tsMs) &&
                Objects.equals(snapshot, source.snapshot) &&
                Objects.equals(db, source.db) &&
                Objects.equals(sequence, source.sequence) &&
                Objects.equals(schema, source.schema) &&
                Objects.equals(table, source.table) &&
                Objects.equals(changeLsn, source.changeLsn) &&
                Objects.equals(commitLsn, source.commitLsn) &&
                Objects.equals(eventSerialNo, source.eventSerialNo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(version, connector, name, tsMs, snapshot, db, sequence, schema, table, changeLsn, commitLsn, eventSerialNo);
    }

    @Override
    public String toString() {
        return "Source{" +
                "version='" + version + '\'' +
                ", connector='" + connector + '\'' +
                ", name='" + name + '\'' +
                ", tsMs=" + tsMs +
                ", snapshot='" + snapshot + '\'' +
                ", db='" + db + '\'' +
                ", sequence='" + sequence + '\'' +
                ", schema='" + schema + '\'' +
                ", table='" + table + '\'' +
                ", changeLsn='" + changeLsn + '\'' +
                ", commitLsn='" + commitLsn + '\'' +
                ", eventSerialNo=" + eventSerialNo +
                '}';
    }
}
