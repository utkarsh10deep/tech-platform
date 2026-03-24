package com.flexiwms.platform.infrastructure.resources.blackhole;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class BlackHoleOperations implements ResourceOperations {

    private static final Logger log = LogManager.getLogger(BlackHoleOperations.class);

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition resourceDefinition) {
        return CompletableFuture.completedFuture(ReadResult.EMPTY);
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition resourceDefinition,
                                                final Message message) {

        final var blackHoleDefinition = (BlackHoleDefinition) resourceDefinition;

        if (blackHoleDefinition.logWrite()) {
            log.info("Putting message id={} to black hole name={}",
                    message.getId(),
                    blackHoleDefinition.getName());
        }

        return CompletableFuture.completedFuture(WriteResult.EMPTY);
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation information,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {
        return ConsumeToken.EMPTY;
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(final WriteInformation writeInfo,
                                                        final ResourceDefinition resourceDefinition,
                                                        final List<Message> messages) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition definition)
            throws NonTransientException {
        throw new UnsupportedOperationException();
    }
}
