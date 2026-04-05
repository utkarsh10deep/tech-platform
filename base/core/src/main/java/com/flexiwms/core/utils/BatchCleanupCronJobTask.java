package com.flexiwms.core.utils;

import com.google.common.io.Resources;
import com.flexiwms.platform.infrastructure.persistence.operation.query.Queries;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryProperties;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The BatchCleanupCronJobTask can be used to clean up old records after configured number of days
 * from the configured resource using supplied clean up query in specific batch size.
 */
public class BatchCleanupCronJobTask {

    private static final int DAY_IN_MINUTES = 1440;
    private static final int AUTO_COMPLETE_CLEANUP_IN_MINUTES_DEFAULT = 1440;
    private static final String CREATED_AT = "created_at";
    private static final String BATCH_SIZE = "batch_size";
    private static final String DATE_TIME_FORMAT = "uuuu-MM-dd HH:mm:ss.SSS";
    private final int autoCleanUpInMinutes;
    private final Logger log = LogManager.getLogger(BatchCleanupCronJobTask.class);
    private String queryResourcePath;
    private int cutOffMinutes;
    private String cleanUpResourceUri;
    private int cleanUpBatchSize;

    private final int minimumCutOffMinutes;

    public BatchCleanupCronJobTask() {
        this(DAY_IN_MINUTES, AUTO_COMPLETE_CLEANUP_IN_MINUTES_DEFAULT);
    }

    public BatchCleanupCronJobTask(int minimumCutOffMinutes) {
        this(minimumCutOffMinutes, AUTO_COMPLETE_CLEANUP_IN_MINUTES_DEFAULT);
    }

    public BatchCleanupCronJobTask(int minimumCutOffMinutes, int autoCleanUpInMinutes) {
        this.minimumCutOffMinutes = minimumCutOffMinutes;
        this.autoCleanUpInMinutes = autoCleanUpInMinutes;
    }

    public CompletableFuture<BatchQueryResult> run() {
        List<BatchQueryResultItem> successBatchRecords = new ArrayList<>();
        List<BatchQueryResultItem> failedBatchRecords = new ArrayList<>();

        try {
            //Not sure if we need this validation but one should not delete fresh records using cron job
            if (cutOffMinutes < minimumCutOffMinutes) {
                return CompletableFuture.failedFuture(
                        new Exception(String.format("The minimum allowed cut off time is %d minutes.", minimumCutOffMinutes))
                );
            }

            Map<String, Object> params = Map.of(
                    CREATED_AT, getCutOffTime(),
                    BATCH_SIZE, getCleanUpBatchSize()
            );
            var rd = ResourceFactory.parse(cleanUpResourceUri);
            String cleanUpQuery = getQuery();
            long start = System.currentTimeMillis();
            long maxExecutionTime = Duration.ofMinutes(autoCleanUpInMinutes).toMillis();
            while (System.currentTimeMillis() - start < maxExecutionTime) {
                CompletableFuture<QueryResult> queryResult = Queries.execute(QueryProperties.EMPTY, rd, cleanUpQuery, params)
                        .whenComplete((QueryResult result, Throwable ex) ->
                                cleanUpBatchRecords(ex, result, successBatchRecords, failedBatchRecords));
                if (queryResult.isDone()) {
                    String deletedRecordsSize = new String(
                            queryResult.get().getResults().get(0).getData(),
                            StandardCharsets.UTF_8
                    );
                    log.info("deleted records size {}", deletedRecordsSize);
                    if (Integer.parseInt(deletedRecordsSize) < cleanUpBatchSize) {
                        return CompletableFuture.completedFuture(
                                new BatchQueryResult(successBatchRecords, failedBatchRecords)
                        );
                    }
                }
            }
        } catch (Exception e) {
            Thread.currentThread().interrupt();
            log.error("There was an error cleaning up", e);
            return CompletableFuture.failedFuture(e);
        }

        return CompletableFuture.completedFuture(new BatchQueryResult(successBatchRecords, failedBatchRecords));
    }

    private void cleanUpBatchRecords(Throwable ex,
                                     QueryResult result,
                                     List<BatchQueryResultItem> successBatchRecords,
                                     List<BatchQueryResultItem> failedBatchRecords) {
        if (ex == null) {
            log.info("Cleaned up older than {} minutes records in batch", cutOffMinutes);
            if (Integer.parseInt(new String(result.getResults().get(0).getData(), StandardCharsets.UTF_8)) != 0) {
                successBatchRecords.add(new BatchQueryResultItem(result, null));
            }
        } else {
            log.error(() -> "Batch failed to clean up");
            failedBatchRecords.add(new BatchQueryResultItem(result, null));
        }
    }

    private String getQuery() throws IOException {
        var resourceFile = Resources.getResource(queryResourcePath);
        return Resources.toString(resourceFile, StandardCharsets.UTF_8);
    }

    protected String getCutOffTime() {
        final var dateTime = DateTimeUtil.getUtcNow();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern(DATE_TIME_FORMAT);
        return dtf.format(dateTime.minusMinutes(cutOffMinutes));
    }

    public BatchCleanupCronJobTask setQueryResourcePath(String queryResourcePath) {
        this.queryResourcePath = queryResourcePath;
        return this;
    }

    public BatchCleanupCronJobTask setCutOffDays(int cutOffDays) {
        this.cutOffMinutes = cutOffDays * DAY_IN_MINUTES;
        return this;
    }

    public BatchCleanupCronJobTask setCutOffMinutes(int cutOffMinutes) {
        this.cutOffMinutes = cutOffMinutes;
        return this;
    }

    protected int getCutOffMinutes() {
        return cutOffMinutes;
    }

    public BatchCleanupCronJobTask setCleanUpResourceUri(String cleanUpResourceUri) {
        this.cleanUpResourceUri = cleanUpResourceUri;
        return this;
    }

    public BatchCleanupCronJobTask setCleanUpBatchSize(int cleanUpBatchSize) {
        this.cleanUpBatchSize = cleanUpBatchSize;
        return this;
    }

    public int getCleanUpBatchSize() {
        return cleanUpBatchSize;
    }
}
