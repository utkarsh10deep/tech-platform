package com.flexiwms.platform.infrastructure.operation.read;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.Optional;

public interface ReadResult {
    Optional<Message> getResult();

    ReadResult EMPTY = Optional::empty;
}
