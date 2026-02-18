package com.flexiwms.platform.infrastructure.operation;

import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.util.concurrent.CompletableFuture;

public interface ResourceOperations {
    CompletableFuture<ReadResult> read(ReadInformation readInfo, ResourceDefinition resourceDefinition);
    CompletableFuture<ReadManyResult> readMany(ReadInformation readInfo, ResourceDefinition resourceDefinition);
    CompletableFuture<WriteResult> write(WriteInformation writeInfo, ResourceDefinition resourceDefinition);
    CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo, ResourceDefinition resourceDefinition);
    ConsumeToken consume(ConsumeInformation consumeInfo, ResourceDefinition resourceDefinition, Function<Message, CompletableFuture<ConsumeResult>> consumer);
}
