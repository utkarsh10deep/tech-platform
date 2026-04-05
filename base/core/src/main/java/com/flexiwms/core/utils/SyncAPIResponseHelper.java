package com.flexiwms.core.utils;


import com.flexiwms.core.exception.ApplicationException;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.read.ReadProperties;
import com.flexiwms.platform.infrastructure.operation.read.Reader;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.ws.rs.container.AsyncResponse;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

public class SyncAPIResponseHelper {
    private static final Logger log = LogManager.getLogger(SyncAPIResponseHelper.class);

    private SyncAPIResponseHelper() {
    }

    public static final Map<String, Object> getHeadersAsMap(HttpHeaders headers, Predicate<String> headerKeyFilter) {
        var metadata = new HashMap<String, Object>();
        headers.getRequestHeaders()
                .entrySet()
                .stream()
                .filter(entry -> headerKeyFilter.test(entry.getKey()))
                .forEach(entry -> entry.getValue().stream().findFirst().ifPresent(val -> metadata.put(entry.getKey(), val)));
        return metadata;
    }

    public static void getReadResponse(ReadProperties props, ResourceDefinition resourceDefinition, Response.Status status, AsyncResponse asyncResponse, OperationContext context) {
        Reader.read(context, props, resourceDefinition)
                .whenComplete((readResult, exception) -> {
                    if (exception != null) {
                        log.error("Read operation on {} failed with exception: {}", resourceDefinition::getUri, () -> exception);
                        asyncResponse.resume(new ApplicationException(exception, resourceDefinition.getUri().getBytes()));
                    } else {
                        var body = readResult.getResult().map(result -> result.getData()).orElseGet(() -> new byte[0]);
                        try {
                            log.debug("Read operation on {} successful {}", resourceDefinition::getUri, () -> new String(body));
                            asyncResponse.resume(Response.status(status).entity(body).build());
                        } catch (Exception ex) {
                            log.error("Json serializer failed to parse the response {}", () -> ex);
                            asyncResponse.resume(new ApplicationException(ex, body));
                        }
                    }
                });
    }

    public static void getWriteResponse(WriteProperties props, Message message, ResourceDefinition resourceDefinition, Response.Status status, AsyncResponse asyncResponse, OperationContext context) {
        Writer.write(context, props, resourceDefinition, message)
                .whenComplete((writeResult, exception) -> {
                    if (exception != null) {
                        log.error("Failed to publish message: {} with the exception: {}", () -> Arrays.toString(message.getData()), () -> exception);
                        asyncResponse.resume(new ApplicationException(exception, message.getData()));
                    } else {
                        log.debug("Write operation succeeded, Successfully wrote to sink : {}", resourceDefinition::getUri);
                        asyncResponse.resume(Response.status(status).entity(writeResult.getData()).build());
                    }
                    message.dispose();
                });
    }
}
