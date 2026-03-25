package com.flexiwms.platform.infrastructure.operation;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.List;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public interface ResourceOperations {
    CompletableFuture<ReadResult> read(ReadInformation readInfo, ResourceDefinition resourceDefinition);
    CompletableFuture<ReadManyResult> readMany(ReadInformation readInfo, ResourceDefinition resourceDefinition);
    CompletableFuture<WriteResult> write(WriteInformation writeInfo, ResourceDefinition resourceDefinition, Message message);

    CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo, ResourceDefinition resourceDefinition, List<Message> messages);
    ConsumeToken consume(ConsumeInformation consumeInfo, ResourceDefinition resourceDefinition, Function<Message, CompletableFuture<ConsumeResult>> consumer);
}
