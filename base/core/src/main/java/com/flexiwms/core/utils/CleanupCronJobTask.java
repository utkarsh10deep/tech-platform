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
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class CleanupCronJobTask {

    private static final String CREATED_AT = "created_at";
    private static final String DATE_TIME_FORMAT = "uuuu-MM-dd HH:mm:ss.SSS";

    private final Logger log = LogManager.getLogger(CleanupCronJobTask.class);

    private String queryResourcePath;
    private int cutOffDays;
    private String cleanUpResourceUri;

    public CompletableFuture<QueryResult> run() {
        try {
            // Not sure if we need this validation but one should not delete fresh records using cron job
            if (cutOffDays < 1) {
                return CompletableFuture.failedFuture(
                        new Exception("This task can delete records which are NOT older than a day")
                );
            }

            Map<String, Object> params = Map.of(
                    CREATED_AT, getCutOffTime()
            );

            var rd = ResourceFactory.parse(cleanUpResourceUri);
            String cleanupQuery = getQuery();

            return Queries.execute(QueryProperties.EMPTY, rd, cleanupQuery, params)
                    .whenComplete((QueryResult result, Throwable ex) -> {
                        if (result != null) {
                            log.info("Cleaned up older than {} days records", cutOffDays);
                        } else {
                            log.error("Cleanup query did not run successfully");
                        }
                    });

        } catch (Exception e) {
            log.error("There was an error cleaning up", e);
            return CompletableFuture.failedFuture(e);
        }
    }

    private String getQuery() throws IOException {
        var resourceFile = Resources.getResource(queryResourcePath);
        return Resources.toString(resourceFile, StandardCharsets.UTF_8);
    }

    protected String getCutOffTime() {
        final var dateTime = DateTimeUtil.getUtcNow();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern(DATE_TIME_FORMAT);
        return dtf.format(dateTime.minusDays(cutOffDays));
    }

    public CleanupCronJobTask setQueryResourcePath(String queryResourcePath) {
        this.queryResourcePath = queryResourcePath;
        return this;
    }

    public CleanupCronJobTask setCutOffDays(int cutOffDays) {
        this.cutOffDays = cutOffDays;
        return this;
    }

    public CleanupCronJobTask setCleanUpResourceUri(String cleanUpResourceUri) {
        this.cleanUpResourceUri = cleanUpResourceUri;
        return this;
    }
}
