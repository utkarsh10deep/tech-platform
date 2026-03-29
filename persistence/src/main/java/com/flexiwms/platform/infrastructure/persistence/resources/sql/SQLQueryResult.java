package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.data.ObjectPoolItemBookKeeping;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.platform.infrastructure.utils.DateTimeUtil.getUtcNow;

public class SQLQueryResult extends ObjectPoolItemBookKeeping
        implements QueryResult, ObjectPool.ObjectPoolItem<SQLQueryResult> {

    private List<Message> results;
    private ObjectPool.Disposer<SQLQueryResult> disposer;

    public SQLQueryResult(final List<byte[]> queryResults, boolean isPooled) {
        results =
                queryResults
                        .stream()
                        .map(isPooled
                                ? this::getPooledMessage
                                : this::createMessage)
                        .toList();
    }

    private Message createMessage(final byte[] data) {
        return new Message()
                .setName("")
                .setData(data)
                .setTimestamp(getUtcNow());
    }

    private Message getPooledMessage(final byte[] data) {
        return MessagePool.getInstance().get()
                .setName("")
                .setData(data)
                .setTimestamp(getUtcNow());
    }

    @Override
    public List<Message> getResults() {
        return results;
    }

    @Override
    public SQLQueryResult initialize(ObjectPool.Disposer<SQLQueryResult> disposer) {
        this.disposer = disposer;
        return this;
    }

    @Override
    public SQLQueryResult reset() {
        this.results = new ArrayList<>();
        return this;
    }
}
