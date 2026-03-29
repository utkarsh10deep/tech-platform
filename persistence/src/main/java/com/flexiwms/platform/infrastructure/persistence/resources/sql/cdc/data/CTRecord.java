package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CTRecord {

    @JsonProperty("__$start_lsn")
    private String startLsn;

    @JsonProperty("__$seqval")
    private String eqval;

    @JsonProperty("__$command_id")
    private String commandId;

    public String getStartLsn() {
        return startLsn;
    }

    public void setStartLsn(String startLsn) {
        this.startLsn = startLsn;
    }

    public String getEqval() {
        return eqval;
    }

    public void setEqval(String eqval) {
        this.eqval = eqval;
    }

    public String getCommandId() {
        return commandId;
    }

    public void setCommandId(String commandId) {
        this.commandId = commandId;
    }

    @Override
    public String toString() {
        return "CTRecord{" +
                "startLsn='" + startLsn + '\'' +
                ", eqval='" + eqval + '\'' +
                ", commandId='" + commandId + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CTRecord ctRecord = (CTRecord) o;
        return Objects.equals(startLsn, ctRecord.startLsn) &&
                Objects.equals(eqval, ctRecord.eqval) &&
                Objects.equals(commandId, ctRecord.commandId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(startLsn, eqval, commandId);
    }
}
