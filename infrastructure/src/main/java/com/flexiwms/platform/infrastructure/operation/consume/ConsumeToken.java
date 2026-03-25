package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.Action;
import com.flexiwms.platform.infrastructure.function.FutureConsumer;

import java.util.concurrent.CompletableFuture;

public class ConsumeToken {

    private static final FutureConsumer<Message> EMPTY_COMPLETE =
            __ -> CompletableFuture.completedFuture(true);

    public static final ConsumeToken EMPTY =
            new ConsumeToken(Action.NOTHING, Action.NOTHING, EMPTY_COMPLETE);

    private final Action checkpoint;
    private final Action cancel;
    private final FutureConsumer<Message> complete;

    public ConsumeToken(final Action checkpoint,
                        final Action cancel) {
        this(checkpoint, cancel, EMPTY_COMPLETE);
    }

    public ConsumeToken(final Action checkpoint,
                        final Action cancel,
                        final FutureConsumer<Message> complete) {
        this.checkpoint = checkpoint;
        this.cancel = cancel;
        this.complete = complete;
    }

    public void checkpoint() {
        this.checkpoint.invoke();
    }

    public void cancel() {
        this.cancel.invoke();
    }

    public CompletableFuture<Boolean> complete(final Message message) {
        return this.complete.accept(message);
    }
}
