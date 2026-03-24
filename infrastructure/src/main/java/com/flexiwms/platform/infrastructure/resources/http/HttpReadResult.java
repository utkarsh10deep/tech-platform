package com.flexiwms.platform.infrastructure.resources.http;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;

import java.util.Optional;

public class HttpReadResult {
    private Message result;

    HttpReadResult(final HttpRequestResult requestResult) {
        this.result = MessagePool
                .getInstance()
                .get()
                .setId(UUIDUtil.newUUUIDWithoutDashes())
                .setName("")
                .setData(requestResult.getBody())
                .addMetadata(requestResult.getHeaders())
                .setTimestamp(getUtcNow());
    }

    public Optional<Message> getResult() {
        return Optional.ofNullable(result);
    }
}
