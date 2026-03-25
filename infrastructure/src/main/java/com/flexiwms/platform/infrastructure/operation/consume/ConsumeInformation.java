package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationInformation;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

import java.util.Optional;
import java.util.function.Function;

public class ConsumeInformation extends OperationInformation {

    private final String pipelineName;
    private final int parallelismFactor;
    private final Function<Message.Metadata, Optional<String>> partitionId;

    ConsumeInformation(final String pipelineName,
                       final TraceHeaders traceHeaders,
                       final OperationHeaders operationHeaders,
                       final Function<Message.Metadata, Optional<String>> partitionId,
                       final int parallelismFactor) {

        super(traceHeaders, operationHeaders);
        this.pipelineName = pipelineName;
        this.partitionId = partitionId;
        this.parallelismFactor = parallelismFactor;
    }

    public int getParallelismFactor() {
        return parallelismFactor;
    }

    public String getPipelineName() {
        return pipelineName;
    }

    public Function<Message.Metadata, Optional<String>> getPartitionId() {
        return partitionId;
    }
}
