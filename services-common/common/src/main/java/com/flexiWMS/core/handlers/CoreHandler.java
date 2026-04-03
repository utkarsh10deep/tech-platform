package com.flexiwms.core.handlers;

import com.flexiWMS.common.wms.contract.WMSFacilityInformation;
import com.flexiwms.core.adapters.DataAdapter;
import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;

import java.util.concurrent.CompletableFuture;

public class CoreHandler<D, H> extends Handler<D, H> {

    public CoreHandler(final String source,
                       final String sink,
                       final Class<D> decoded,
                       final Class<H> handled,
                       final DataAdapter sourceAdapter,
                       final DataAdapter sinkAdapter) {
        super(source, sink, decoded, handled, sourceAdapter, sinkAdapter);
    }

    public CoreHandler(final String sink,
                       final Class<D> decoded,
                       final Class<H> handled,
                       final DataAdapter sourceAdapter,
                       final DataAdapter sinkAdapter) {
        this("", sink, decoded, handled, sourceAdapter, sinkAdapter);
    }

    @Override
    public CompletableFuture<ConsumeResult> interpret(final H handled, final OperationContext context) {
        return ResourceHelper.write(
                handled,
                getHandledIds(),
                getSinkDefinition(),
                getSinkAdapter(),
                getWriteProperties(),
                WMSFacilityInformation.getFacilityMetadata(),
                context
        ).thenApply(ignored -> ConsumeResult.EMPTY);
    }
}
