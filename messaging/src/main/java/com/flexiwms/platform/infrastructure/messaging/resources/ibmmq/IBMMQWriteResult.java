package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq;

import com.flexiwms.platform.infrastructure.operation.write.WriteResult;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

public record IBMMQWriteResult(byte[] data) implements WriteResult {

    @Override
    public byte[] getData() {
        return data;
    }

    @Override
    public Map<String, Object> getMetadata() {
        return Collections.emptyMap();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IBMMQWriteResult that = (IBMMQWriteResult) o;
        return Arrays.equals(data, that.data);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(data);
    }

    @Override
    public String toString() {
        return "IBMMQWriteResult{" +
                "data=" + new String(data) +
                '}';
    }
}
