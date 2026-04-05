package com.flexiwms.platform.infrastructure.sideaccess;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.SideAccessDataParseException;
import com.flexiwms.platform.infrastructure.exceptions.SideAccessException;
import com.flexiwms.platform.infrastructure.exceptions.SideAccessMessageExecutionException;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.ThreadUtil;
import com.sun.net.httpserver.HttpExchange;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.CompletableFuture;

import static com.flexiwms.platform.infrastructure.sideaccess.common.Constants.PLATFORM_HTTP_REPLAY_HEADER_NUMBER;

public class SideAccessOperation {

    private static final Logger log = LogManager.getLogger(SideAccessOperation.class);
    private static final long MIN_BACKOFF_MILLIS = 100;
    private static final long MAX_BACKOFF_MILLIS = 10_000;
    private static final long OPERATION_MAX_IDLE_TIME_SECONDS = 240;

    SideAccessMessageFetcher messageFetcher;
    ReplayToPipelineRequest replayToPipelineRequest;
    String response = null;

    public void tryGetData(HttpExchange exchange) {
        try {
            InputStream input = exchange.getRequestBody();
            StringBuilder stringBuilder = new StringBuilder();
            new BufferedReader(new InputStreamReader(input))
                    .lines()
                    .forEach(stringBuilder::append);

            replayToPipelineRequest = JsonHelper.getInstance()
                    .deserializeFromString(ReplayToPipelineRequest.class, stringBuilder.toString());

            if (replayToPipelineRequest == null || !replayToPipelineRequest.validate()) {
                throw new SideAccessDataParseException("Invalid request data");
            }
        } catch (Exception ex) {
            response = "Error while parsing data. Error: " + ex.getMessage();
        }
    }

    public void tryStartOperation() {
        tryInitiateRemoteConsumption();
        if (response == null) {
            tryKickOffMessageExecutions();
        }
    }

    public void tryInitiateMessageFetcher() {
        try {
            log.info("Initiating message fetcher for deadletter source uri {}", replayToPipelineRequest.getSourceUri());
            messageFetcher = new SideAccessMessageFetcher(replayToPipelineRequest.getSourceUri());
        } catch (Exception ex) {
            response = "Aborted before any pipeline executions. Error: " + ex.getMessage();
        }
    }

    public void tryInitiateRemoteConsumption() {
        tryInitiateMessageFetcher();
        if (response == null) {
            try {
                log.info("Initiating remote consumption session with message-processor");
                messageFetcher.initiateRemoteConsumption();
            } catch (Exception ex) {
                if (ex instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                response = "Error while initiating remote consumption. Error: " + ex.getMessage();
            }
        }

        if (response != null && messageFetcher != null) {
            messageFetcher.close();
        }
    }

    public void tryKickOffMessageExecutions() {
        try {
            log.info(
                    "Attempting message executions now that remote consumption has been initiated from deadletter source {}",
                    replayToPipelineRequest.getSourceUri()
            );
            CompletableFuture.runAsync(() -> fetchAndExecuteLoop(messageFetcher, replayToPipelineRequest))
                    .whenComplete((Void result, Throwable ex) -> {
                        if (ex != null) {
                            log.error(
                                    "DeadLetter replay via side access ended with error message: {} cause: {}",
                                    ex.getMessage(),
                                    ex.getCause()
                            );
                        }
                        messageFetcher.close();
                    });
        } catch (Exception ex) {
            response = "Error while initiating fetch and execute operation. Error: " + ex.getMessage();
        }
    }

    private void fetchAndExecuteLoop(SideAccessMessageFetcher messageFetcher, ReplayToPipelineRequest replayData)
            throws SideAccessException {
        SideAccessPipelineExecutor executor = new SideAccessPipelineExecutor(replayData.getPipelineName());
        var state = new FetchAndExecuteState();
        while (state.isValid()) {
            Message m = null;
            state.setShouldBackoff(false);
            try {
                m = messageFetcher.getNextMessageFromDeadLetter();
            } catch (Exception e) {
                log.debug(
                        "No new message from message-processor. Error message: {} Cause: {}",
                        e::getMessage,
                        e::getCause
                );
                state.setShouldBackoff(true);
            }

            if (m != null) {
                handleFetchedMessageAndDispose(m, executor, state);
            } else {
                log.debug("No message retrieved from message-processor");
                state.setShouldBackoff(true);
            }

            state.updateAndObserveBackoff();
        }

        if (state.getErrorMessage() != null) {
            log.error(
                    "Replay via side access concluded due to error while executing pipeline: {}",
                    state::getErrorMessage
            );
            throw new SideAccessMessageExecutionException(
                    replayData.getSourceUri(),
                    replayData.getPipelineName(),
                    state.getErrorMessage()
            );
        } else {
            log.info(
                    "Replay via side access concluded with {} messages replayed as there were no new messages from message-processor for {} seconds. Source URI {} Operation ID {}",
                    executor::getNumberOfExecutions,
                    () -> OPERATION_MAX_IDLE_TIME_SECONDS,
                    messageFetcher::getSourceUri,
                    messageFetcher::getOperationId
            );
        }
    }

    private void handleFetchedMessageAndDispose(
            Message m,
            SideAccessPipelineExecutor executor,
            FetchAndExecuteState state) {
        if (m.getMetadata().containsKey(PLATFORM_HTTP_REPLAY_HEADER_NUMBER)) {
            String actualMessageNumber = (String) m.getMetadata().get(PLATFORM_HTTP_REPLAY_HEADER_NUMBER);
            if (Long.parseLong(actualMessageNumber) != executor.getNumberOfExecutions() + 1) {
                log.error(
                        "Received message #{} from message-processor but expected #{}",
                        () -> actualMessageNumber,
                        () -> executor.getNumberOfExecutions() + 1
                );
                state.setShouldBackoff(true);
            } else {
                m.getMetadata().remove(PLATFORM_HTTP_REPLAY_HEADER_NUMBER);
                state.recordExecution(executor.executePipeline(m));
            }
        } else {
            log.debug(
                    "Retrieved response from message-processor does not contain message number header key {}.",
                    () -> PLATFORM_HTTP_REPLAY_HEADER_NUMBER
            );
            state.setShouldBackoff(true);
        }
        m.dispose();
    }

    private static class FetchAndExecuteState {
        String errorMessage = null;
        boolean shouldBackoff = false;
        private long backoffMillis;
        ZonedDateTime latestUpdate;

        public FetchAndExecuteState() {
            latestUpdate = DateTimeUtil.getUtcNow();
            backoffMillis = 0;
        }

        public boolean isValid() {
            return errorMessage == null
                    && ChronoUnit.SECONDS.between(latestUpdate, DateTimeUtil.getUtcNow()) < OPERATION_MAX_IDLE_TIME_SECONDS;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setShouldBackoff(boolean shouldBackoff) {
            this.shouldBackoff = shouldBackoff;
        }

        public void recordExecution(String errorMessage) {
            latestUpdate = DateTimeUtil.getUtcNow();
            this.errorMessage = errorMessage;
        }

        public void updateAndObserveBackoff() {
            if (shouldBackoff) {
                if (backoffMillis == 0) {
                    backoffMillis = MIN_BACKOFF_MILLIS;
                } else {
                    backoffMillis = Math.min(backoffMillis * 2, MAX_BACKOFF_MILLIS);
                }
                log.debug("Sleeping for backoffMillis={}", backoffMillis);
                ThreadUtil.sleepCurrentThread(backoffMillis);
            } else {
                backoffMillis = 0;
            }
        }
    }
}
