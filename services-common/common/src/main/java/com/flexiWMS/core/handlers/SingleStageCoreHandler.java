package com.flexiwms.core.handlers;

import com.flexiWMS.common.wms.contract.WMSFacilityInformation;
import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;

import java.util.concurrent.CompletableFuture;

public class SingleStageCoreHandler extends SingleStageHandler {

    public SingleStageCoreHandler(final String source,
                                  final String sink,
                                  final String handlerName) {
        super(source, sink, handlerName);
    }

    protected CompletableFuture<Void> write(Message message, OperationContext context) {
        return ResourceHelper.write(
                message,
                getSinkDefinition(),
                getWriteProperties(),
                WMSFacilityInformation.getFacilityMetadata(),
                context
        );
    }
}
