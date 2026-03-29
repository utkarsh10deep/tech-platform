package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import com.flexiwms.platform.infrastructure.operation.write.WriteResult;

import java.util.Collections;
import java.util.Map;

public class SftpWriteResult implements WriteResult {
    @Override
    public byte[] getData() {
        return new byte[0];
    }

    @Override
    public Map<String, Object> getMetadata() {
        return Collections.emptyMap();
    }
}
