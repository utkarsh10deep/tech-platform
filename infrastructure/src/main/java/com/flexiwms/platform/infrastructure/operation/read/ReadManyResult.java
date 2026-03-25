package com.flexiwms.platform.infrastructure.operation.read;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.Collections;
import java.util.List;

public interface ReadManyResult {
    ReadManyResult EMPTY = Collections::emptyList;
    List<Message> getResults();
}
