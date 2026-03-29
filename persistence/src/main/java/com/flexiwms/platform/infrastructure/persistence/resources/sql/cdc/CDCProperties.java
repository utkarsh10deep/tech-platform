package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc;


import com.flexiwms.platform.infrastructure.data.ResourceProperties;
import io.debezium.connector.sqlserver.Lsn;

public class CDCProperties implements ResourceProperties {

    private Long localOffset;
    private Lsn changeLsn;

    public CDCProperties() {
    }

    public CDCProperties(long localOffset, Lsn changeLsn) {
        this.localOffset = localOffset;
        this.changeLsn = changeLsn;
    }

    public Long getLocalOffset() {
        return localOffset;
    }

    public void setLocalOffset(Long localOffset) {
        this.localOffset = localOffset;
    }

    public Lsn getChangeLsn() {
        return changeLsn;
    }

    public void setChangeLsn(Lsn changeLsn) {
        this.changeLsn = changeLsn;
    }
}
