package com.flexiwms.platform.infrastructure.operation.write;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;

public interface WriteResult {
    WriteResult EMPTY = new WriteResult() {
        @Override
        public byte[] getData() {
            return new byte[0];
        }
        @Override
        public Map<String, Object> getMetadata() {
            return Collections.emptyMap();
        }
    };

    byte[] getData();
    default Optional<String> getVersion() {
        return Optional.empty();
    }
    Map<String, Object> getMetadata();
}
