package com.flexiwms.platform.infrastructure.persistence.operation.query;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.List;

public interface QueryResult {
    List<Message> getResults();
}
