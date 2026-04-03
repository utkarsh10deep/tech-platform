package com.flexiwms.core.handlers;

import com.flexiWMS.common.wms.contract.WMSFacilityInformation;
import com.flexiwms.core.adapters.DataAdapter;
import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public abstract class BulkHandler<D, H> extends BulkHandlerBase<D, H> {

    protected BulkHandler(final String source,
                          final String sink,
                          final Class<D> decoded,
                          final Class<H> handled,
                          final DataAdapter sourceAdapter,
                          final DataAdapter sinkAdapter,
                          final boolean bulkWriteEnabled) {
        super(source, sink, decoded, sourceAdapter, sinkAdapter, bulkWriteEnabled);
    }

    @Override
    public CompletableFuture<ConsumeResult> interpret(final List<H> handled, final OperationContext context) {
        if (handled.isEmpty()) {
            return CompletableFuture.completedFuture(ConsumeResult.EMPTY);
        }

        if (isBulkWriteEnabled()) {
            return ResourceHelper
                    .writeMany(handled, getBulkHandledIds(), getSinkDefinition(), getSinkAdapter(), getWriteProperties(),
                            WMSFacilityInformation.getFacilityMetadata(), context)
                    .thenApply(writeManyResult -> ConsumeResult.EMPTY);
        } else {
            handled.forEach(h ->
                    ResourceHelper
                            .write(h, getBulkHandledIds(), getSinkDefinition(), getSinkAdapter(), getWriteProperties(),
                                    WMSFacilityInformation.getFacilityMetadata(), context).join());
        }

        return CompletableFuture.completedFuture(ConsumeResult.EMPTY);
    }
}
