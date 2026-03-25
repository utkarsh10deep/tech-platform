package com.flexiwms.platform.infrastructure.resources.http;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;

import java.util.Optional;

public class HttpReadResult implements ReadResult {
    private Message result;

    HttpReadResult(final HttpRequestResult requestResult) {
        this.result = MessagePool
                .getInstance()
                .get()
                .setId(UUIDUtil.newUUIDWithoutDashes())
                .setName("")
                .setData(requestResult.getBody())
                .addMetadata(requestResult.getHeaders())
                .setTimestamp(DateTimeUtil.getUtcNow());
    }

    @Override
    public Optional<Message> getResult() {
        return Optional.ofNullable(result);
    }
}
