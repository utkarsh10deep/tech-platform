package com.flexiwms.platform.infrastructure.persistence.resources.persistenceblackhole;

import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryInformation;
import com.flexiwms.platform.infrastructure.operation.headers.PlatformOperationHeaders;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.tracing.headers.W3CTraceHeaders;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceBlackHoleOperationsTest {

    @Test
    void execute_mapOverload_delegatesToObjectOverload() throws Exception {
        PersistenceBlackHoleDefinition def =
                (PersistenceBlackHoleDefinition) PersistenceBlackHoleDefinition.parse("blackhole://bh1?logWrite=false");
        PersistenceBlackHoleOperations ops = new PersistenceBlackHoleOperations();
        QueryInformation qi = new QueryInformation(W3CTraceHeaders.getInstance(), PlatformOperationHeaders.getInstance());
        QueryResult r = ops.execute(qi, def, "SELECT 1", Map.of("k", 1)).get();
        assertNotNull(r);
        assertTrue(r.getResults().isEmpty());
    }

    @Test
    void execute_withLogWrite_completes() throws URISyntaxException, ExecutionException, InterruptedException {
        PersistenceBlackHoleDefinition def =
                (PersistenceBlackHoleDefinition) PersistenceBlackHoleDefinition.parse("blackhole://bh2?logWrite=true");
        PersistenceBlackHoleOperations ops = new PersistenceBlackHoleOperations();
        QueryInformation qi = new QueryInformation(W3CTraceHeaders.getInstance(), PlatformOperationHeaders.getInstance());
        QueryResult r = ops.execute(qi, def, "q", Map.of()).get();
        assertTrue(r.getResults().isEmpty());
    }
}
