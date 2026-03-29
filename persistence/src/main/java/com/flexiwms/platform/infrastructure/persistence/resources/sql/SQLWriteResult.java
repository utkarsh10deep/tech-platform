package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.flexiwms.platform.infrastructure.operation.write.WriteResult;

import java.util.Collections;
import java.util.Map;

public class SQLWriteResult implements WriteResult {
    private final byte[] data;

    SQLWriteResult(byte[] data) {
        this.data = data;
    }

    @Override
    public byte[] getData() {
        return this.data;
    }

    @Override
    public Map<String, Object> getMetadata() {
        return Collections.emptyMap();
    }
}
