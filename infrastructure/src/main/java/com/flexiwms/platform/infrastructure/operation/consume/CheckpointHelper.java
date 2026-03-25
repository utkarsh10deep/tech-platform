package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.Action;
import com.flexiwms.platform.infrastructure.utils.ThreadUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class CheckpointHelper {

    public final static int CHECKPOINT_TRIGGER_MAX_MESSAGE_COUNT =
            Settings.getInstance().getConfigLookup("checkpointHelper.trigger.max.messageCount").map(Integer::parseInt).orElse(100);

    public static final int CHECKPOINT_TRIGGER_MAX_INACTIONS =
            Settings.getInstance().getConfigLookup("checkpointHelper.trigger.max.inactions").map(Integer::parseInt).orElse(5);

    @Deprecated
    public final static int CHECKPOINTHELPER_FORCED_SLEEP_TIME =
            Settings.getInstance().getConfigLookup("checkpointHelper.forced.sleep.time").map(Integer::parseInt).orElse(500);

    public final static int CHECKPOINT_TRIGGER_MAX_DELAY =
            Settings.getInstance().getConfigLookup("checkpointHelper.trigger.max.delay").map(Integer::parseInt).orElse(10000);

    private static final Logger log = LogManager.getLogger(CheckpointHelper.class);

    private static final Object DEFAULT_VALUE = new Object();
    private final ConcurrentHashMap<Message, Object> inProgress = new ConcurrentHashMap<>(16);
    private final Consumer<Boolean> onCheckpoint;
    private final AtomicBoolean lock = new AtomicBoolean(false);
    private int inactionCount = 0;
    private long lastCheckpointAt = System.currentTimeMillis();

    public CheckpointHelper(final Consumer<Boolean> onCheckpoint) {
        this.onCheckpoint = onCheckpoint;
    }

    public Optional<Message> add(final Supplier<Optional<Message>> messageSupplier) {
        final var messageRef = new AtomicReference<Optional<Message>>();
        locked(() -> {
            final var message = messageSupplier.get();
            messageRef.set(message);
            message.ifPresent(this::markInProgress);
        });
        return messageRef.get();
    }

    public void add(final Message message) {
        locked(() -> markInProgress(message));
    }

    private void markInProgress(final Message message) {
        inProgress.put(message, DEFAULT_VALUE);
    }

    public void complete(final Message message) {
        inProgress.remove(message);
    }

    public void checkpoint() {
        final var now = System.currentTimeMillis();
        final var sinceLastCommit = now - lastCheckpointAt;
        final var inProgressCount = getInprogressCount();
        final var force =
                inProgressCount >= CHECKPOINT_TRIGGER_MAX_MESSAGE_COUNT ||
                inactionCount >= CHECKPOINT_TRIGGER_MAX_INACTIONS ||
                sinceLastCommit >= CHECKPOINT_TRIGGER_MAX_DELAY;
        locked(() -> checkpoint(force));
    }

    public int getInprogressCount() {
        return inProgress.size();
    }

    private void checkpoint(final boolean force) {
        if (inProgress.isEmpty()) {
            invokeCheckpoint(false);
        } else {
            if (force) {
                log.warn("Checkpoint forced. Waiting to processes in progress messages inProgressCount={} inactionCount={} sinceLastCommit={}ms", this::getInprogressCount, () -> inactionCount, () -> System.currentTimeMillis() - lastCheckpointAt);
                final var isEmpty = new AtomicBoolean();
                do {
                    ThreadUtil.sleepCurrentThread(CHECKPOINTHELPER_FORCED_SLEEP_TIME);
                    isEmpty.set(inProgress.isEmpty());
                } while (!isEmpty.get());
                log.info("In-progress messages have completed. Checkpointing can now continue");
                invokeCheckpoint(true);
            } else {
                inactionCount++;
                log.warn("There are {} in progress messages. Ignoring request. InactionCount={} ", this::getInprogressCount, () -> inactionCount);
            }
        }
    }

    private void invokeCheckpoint(final boolean forced) {
        log.trace("Performing checkpoint. Forced={}", () -> forced);
        onCheckpoint.accept(forced);
        inactionCount = 0;
        lastCheckpointAt = System.currentTimeMillis();
    }

    private void locked(Action action) {
        while (!lock.compareAndSet(false, true)) {
            Thread.onSpinWait();
        }
        try {
            action.invoke();
        } finally {
            lock.set(false);
        }
    }
}
