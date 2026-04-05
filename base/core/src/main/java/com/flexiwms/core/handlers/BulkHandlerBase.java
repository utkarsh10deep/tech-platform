package com.flexiwms.core.handlers;

import com.flexiwms.core.adapters.DataAdapter;
import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public abstract class BulkHandlerBase<Decoded, Handled> extends Handler<Decoded, List<Handled>> {

    private final boolean bulkWriteEnabled;
    private Function<Handled, Map<String, Optional<String>>> bulkHandledIds;

    protected BulkHandlerBase(String source,
                              String sink,
                              Class<Decoded> decoded,
                              DataAdapter sourceAdapter,
                              DataAdapter sinkAdapter,
                              boolean bulkWriteEnabled) {
        super(source, sink, decoded, (Class<List<Handled>>) (Class) List.class, sourceAdapter, sinkAdapter);
        this.bulkWriteEnabled = bulkWriteEnabled;
        bulkHandledIds = (Handled m) -> Collections.emptyMap();
    }

    public abstract CompletableFuture<Optional<List<Handled>>> handleBulk(Decoded decoded, OperationContext context);

    @Override
    public CompletableFuture<Optional<List<Handled>>> handle(Decoded decoded, OperationContext context) {
        return handleBulk(decoded, context);
    }

    @Override
    public CompletableFuture<ConsumeResult> interpret(List<Handled> handled, OperationContext context) {
        if (bulkWriteEnabled) {
            return ResourceHelper.writeMany(handled, bulkHandledIds, getSinkDefinition(), getSinkAdapter(), getWriteProperties(), context)
                    .thenApply(writeManyResult -> ConsumeResult.EMPTY);
        } else {
            // Note: The inner writes have a join here to force them to write sequentially.
            // This is a conscious exception to the rule taken and should not be used as an example
            // to call join on operations that return a future anywhere else
            handled.forEach(h -> ResourceHelper.write(h, bulkHandledIds, getSinkDefinition(), getSinkAdapter(), getWriteProperties(), context).join());
            return CompletableFuture.completedFuture(ConsumeResult.EMPTY);
        }
    }

    public BulkHandlerBase<Decoded, Handled> setBulkHandledIds(final Function<Handled, Map<String, Optional<String>>> bulkHandledIds) {
        this.bulkHandledIds = bulkHandledIds;
        return this;
    }

    public Function<Handled, Map<String, Optional<String>>> getBulkHandledIds() {
        return bulkHandledIds;
    }

    public boolean isBulkWriteEnabled() {
        return bulkWriteEnabled;
    }
}
