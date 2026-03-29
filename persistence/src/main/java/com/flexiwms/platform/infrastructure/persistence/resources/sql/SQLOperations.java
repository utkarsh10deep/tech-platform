package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.exceptions.TransientException;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResultItem;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryInformation;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.persistence.resources.PersistenceResource;
import com.flexiwms.platform.infrastructure.persistence.resources.SQLFactory;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.CDCOperation;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.IntrospectorUtil;
import com.flexiwms.platform.infrastructure.utils.PrimitiveCheckUtil;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.mapper.MapMapper;
import org.jdbi.v3.core.result.ResultIterable;
import org.jdbi.v3.core.result.ResultProducers;
import org.jdbi.v3.core.statement.PreparedBatch;
import org.jdbi.v3.core.statement.SqlStatement;
import org.jdbi.v3.core.statement.StatementException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import static com.flexiwms.platform.infrastructure.persistence.resources.cosmosDB.Constants.MAX_NO_OF_MESSAGES;

public class SQLOperations implements PersistenceResource {

    private static final Logger log = LogManager.getLogger(SQLOperations.class);
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final ConcurrentHashMap<String, Jdbi> jdbiCache =
            new ConcurrentHashMap<>(64, 0.75f, 2);
    private final MapMapper mapMapper = new MapMapper(false);
    private static final String QUERY_TYPE = "Unknown query type ";

    private Jdbi buildJdbi(SQLDefinition definition) {
        return jdbiCache.computeIfAbsent(definition.getIdentifier(), (String sqlDef) -> {
            HikariDataSource client = new HikariDataSource(definition.getHikariConfig());
            return Jdbi.create(client);
        });
    }

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition definition) {
        return
                select(readInfo, definition, true)
                        .thenApplyAsync(SQLReadResult::new);
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition definition) {
        return
                select(readInfo, definition, false)
                        .thenApplyAsync(SQLReadManyResult::new);
    }

    private CompletableFuture<QueryResult> select(final ReadInformation readInfo,
                                                  final ResourceDefinition definition,
                                                  final boolean topResultOnly) {

        final var sqlDefinition = (SQLDefinition) definition;
        final var query = SQLFactory.getDbOperations(sqlDefinition.getDbType()).select(readInfo, definition, topResultOnly);
        final var queryInfo = new QueryInformation(readInfo.getTraceHeaders(), readInfo.getOperationHeaders());
        return execute(queryInfo, definition, query, Collections.emptyMap());
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition definition,
                                                final com.flexiwms.platform.infrastructure.data.Message message) {

        final var sqlDefinition = (SQLDefinition) definition;
        final var tableName = sqlDefinition.getTableName();
        if (tableName == null) {
            throw new NonTransientException("tableName is required");
        }

        Map<String, Object> queryParams = toObjectMap(message.getData());
        for (Map.Entry<String, Object> entry : queryParams.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Collection<?> || value instanceof Map<?, ?>) {
                entry.setValue(JsonHelper.getInstance().serializeToString(value));
            }
        }

        final String query = switch (sqlDefinition.getQueryType().toLowerCase()) {
            case SQLQueryType.INSERT ->
                    SQLFactory.getDbOperations(sqlDefinition.getDbType()).insert(definition, queryParams);
            case SQLQueryType.UPDATE ->
                    SQLFactory.getDbOperations(sqlDefinition.getDbType()).update(definition, queryParams);
            default -> throw new NonTransientException(QUERY_TYPE + sqlDefinition.getQueryType());
        };

        return execute(new QueryInformation(writeInfo.getTraceHeaders(), writeInfo.getOperationHeaders()),
                definition,
                query,
                queryParams)
                .thenApplyAsync(response ->
                        new SQLWriteResult(
                                response.getResults().stream()
                                        .findFirst()
                                        .map(com.flexiwms.platform.infrastructure.data.Message::getData)
                                        .orElse(new byte[0])));
    }

    @Override
    public ConsumeToken consume(ConsumeInformation information,
                                ResourceDefinition resourceDefinition,
                                Function<com.flexiwms.platform.infrastructure.data.Message, CompletableFuture<ConsumeResult>> consumer) {
        final var sqlDefinition = (SQLDefinition) resourceDefinition;
        if (sqlDefinition.consume()) {
            CDCOperation cdcOperation = new CDCOperation();
            return cdcOperation.consume(information, sqlDefinition, consumer);
        }
        throw new UnsupportedOperationException();
    }

    private Map<String, Object> toObjectMap(byte[] byteArray) {
        try {
            TypeReference<HashMap<String, Object>> typeRef = new TypeReference<>() {
            };
            return mapper.readValue(byteArray, typeRef);
        } catch (IOException e) {
            throw new NonTransientException("Failed to deserialize bytes to object map", e);
        }
    }

    private Map<String, Object> toObjectMap(Object object, boolean useObjectMapper) {
        try {
            Map<String, Object> combinedMap = new HashMap<>();
            TypeReference<HashMap<String, Object>> typeRef = new TypeReference<>() {
            };
            if (object instanceof List) {
                var list = (List<Object>) object;
                for (final var item : list) {
                    var tempMap = useObjectMapper
                            ? mapper.readValue(JsonHelper.getInstance().serializeToBytes(item), typeRef)
                            : IntrospectorUtil.pojoToMap(item);
                    for (var entry : tempMap.entrySet()) {
                        addToMap(combinedMap, entry);
                    }
                }
                return combinedMap;
            } else {
                return useObjectMapper
                        ? mapper.readValue(JsonHelper.getInstance().serializeToBytes(object), typeRef)
                        : IntrospectorUtil.pojoToMap(object);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void addToMap(Map<String, Object> combinedMap, Map.Entry<String, Object> entry) {
        List<Object> list = (List<Object>) combinedMap.getOrDefault(entry.getKey(), new ArrayList<>());
        list.add(entry.getValue());
        combinedMap.put(entry.getKey(), list);
    }

    private byte[] toBytes(Map<String, Object> objectMap) {
        return JsonHelper.getInstance().serializeToBytes(objectMap);
    }

    private void bindBatch(final PreparedBatch batch,
                           final Map<String, Object> parameters) {

        var count = -1;
        for (final var entry : parameters.entrySet()) {
            final var value = entry.getValue();
            if (value instanceof List) {
                final var size = ((List<?>) value).size();
                if (count == -1) {
                    count = size;
                } else if (size != count) {
                    throw new NonTransientException("For batch queries all parameters must be of the same size");
                }
            }
        }

        for (var i = 0; i < count; i++) {
            for (final var entry : parameters.entrySet()) {
                batch.bind(entry.getKey(), ((List<?>) entry.getValue()).get(i));
            }
            batch.add();
        }
    }

    private void bindParameters(final SqlStatement<?> statement,
                                final Map<String, Object> parameters) {
        for (final var parameter : parameters.entrySet()) {
            final var key = parameter.getKey();
            final var value = parameter.getValue();
            if (value instanceof List) {
                statement.bindList(key, (List<?>) value);
            } else {
                statement.bind(key, value);
            }
        }
    }

    private List<byte[]> performTransaction(final SQLDefinition sqlDefinition,
                                            final String query,
                                            final Map<String, Object> allQueryParameters,
                                            final Handle transactionHandle) {

        final var results = new ArrayList<byte[]>(30);
        final var delimiter = sqlDefinition.getDelimiter();
        final var allQueries =
                Strings.isNullOrEmpty(delimiter)
                        ? new String[]{query}
                        : query.split(delimiter);

        for (final var singleQuery : allQueries) {
            if (Strings.isNullOrEmpty(singleQuery)) {
                continue;
            }

            final PreparedBatch batch;
            if (sqlDefinition.isBatch()) {
                batch = transactionHandle.prepareBatch(singleQuery);
                bindBatch(batch, allQueryParameters);
            } else {
                batch = transactionHandle.prepareBatch(singleQuery);
                bindParameters(batch, allQueryParameters);
            }

            final var batchResults = ResultIterable.of(batch.executeAndGetModCount());
            batchResults.stream().map(num -> num.toString().getBytes()).forEach(results::add);
        }

        transactionHandle.commit();
        return results;
    }

    private SQLQueryResult executeWith(final ResourceDefinition resourceDefinition,
                                       final String query,
                                       final Map<String, Object> queryParameters) {
        return executeHelper(resourceDefinition, query, queryParameters);
    }

    private SQLQueryResult executeWith(final ResourceDefinition resourceDefinition,
                                       final String query,
                                       final Object queryParameters,
                                       final Map<String, Object> additionalQueryParameters) {

        var queryParameterMap = toObjectMap(queryParameters, ((SQLDefinition) resourceDefinition).useObjectMapper());
        var allQueryParameters = new HashMap<String, Object>();
        allQueryParameters.putAll(queryParameterMap);
        allQueryParameters.putAll(additionalQueryParameters);
        return executeHelper(resourceDefinition, query, allQueryParameters);
    }

    private SQLQueryResult executeHelper(final ResourceDefinition resourceDefinition,
                                         final String query,
                                         final Map<String, Object> allQueryParameters) {
        final var definition = (SQLDefinition) resourceDefinition;
        final var jdbi = buildJdbi(definition);
        return jdbi.withHandle((Handle handle) -> {
            try {
                final List<byte[]> results;
                switch (definition.getQueryType().toLowerCase()) {
                    case SQLQueryType.QUERY:
                        final var statement = handle.createQuery(query);
                        bindParameters(statement, allQueryParameters);
                        final var queryResults = statement.execute(ResultProducers.returningResults());
                        results = queryResults.map(mapMapper).stream().map(this::toBytes).toList();
                        break;
                    case SQLQueryType.UPDATE, SQLQueryType.INSERT:
                        results = handle.inTransaction(transactionHandle ->
                                performTransaction(definition, query, allQueryParameters, transactionHandle));
                        break;
                    default:
                        throw new NonTransientException(QUERY_TYPE + definition.getQueryType());
                }
                return new SQLQueryResult(results, definition.isPooledResponse());
            } catch (StatementException e) {
                throw new NonTransientException(e);
            } catch (Exception e) {
                throw new TransientException(e);
            }
        });
    }

    @Override
    public CompletableFuture<QueryResult> execute(final QueryInformation queryInfo,
                                                  final ResourceDefinition resourceDefinition,
                                                  final String query,
                                                  final Object queryParameters,
                                                  final Map<String, Object> additionalQueryParameters) {

        if (PrimitiveCheckUtil.isWrapperType(queryParameters.getClass())) {
            throw new UnsupportedOperationException("Operation does not support primitive data types");
        }

        return CompletableFuture.supplyAsync(() ->
                executeWith(resourceDefinition, query, queryParameters, additionalQueryParameters));
    }

    @Override
    public CompletableFuture<QueryResult> execute(final QueryInformation queryInfo,
                                                  final ResourceDefinition resourceDefinition,
                                                  final String query,
                                                  final Map<String, Object> queryParameters) {

        return CompletableFuture.supplyAsync(() ->
                executeWith(resourceDefinition, query, queryParameters));
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo,
                                                        ResourceDefinition resourceDefinition,
                                                        List<com.flexiwms.platform.infrastructure.data.Message> messages) {

        List<WriteManyResultItem> failedResults = Collections.synchronizedList(new ArrayList<>());
        List<WriteManyResultItem> successResults = Collections.synchronizedList(new ArrayList<>());

        if (messages.size() > MAX_NO_OF_MESSAGES) {
            throw new NonTransientException("no. of messages are greater than the supported value, currently 1,000,000 messages are supported");
        }

        final var sqlDefinition = (SQLDefinition) resourceDefinition;
        sqlDefinition.setBatch(true);
        final var numberOfDocumentsForEachCheckpoint = sqlDefinition.getWriteManyBatchSize();

        final var tableName = sqlDefinition.getTableName();
        if (tableName == null) {
            throw new NonTransientException("tableName is required");
        }

        final AtomicInteger counter = new AtomicInteger();
        final Collection<List<com.flexiwms.platform.infrastructure.data.Message>> msgsChunks = messages.stream()
                .collect(Collectors.groupingBy(
                        it -> counter.getAndIncrement() / numberOfDocumentsForEachCheckpoint))
                .values();

        return CompletableFuture.allOf(
                        msgsChunks.stream().map(
                                msgs -> {
                                    List<Map<String, Object>> queryParams = new ArrayList<>();
                                    msgs.forEach(msg -> {
                                        Map<String, Object> params = toObjectMap(msg.getData());
                                        queryParams.add(params);
                                    });
                                    final var updateParams = new HashMap<String, Object>();
                                    queryParams.forEach(q -> {
                                        for (Map.Entry<String, Object> entry : q.entrySet()) {
                                            addToMap(updateParams, entry);
                                        }
                                    });

                                    final String query = switch (sqlDefinition.getQueryType().toLowerCase()) {
                                        case SQLQueryType.INSERT ->
                                                SQLFactory.getDbOperations(sqlDefinition.getDbType()).insert(resourceDefinition, updateParams);
                                        case SQLQueryType.UPDATE ->
                                                SQLFactory.getDbOperations(sqlDefinition.getDbType()).update(resourceDefinition, updateParams);
                                        default -> throw new NonTransientException(QUERY_TYPE + sqlDefinition.getQueryType());
                                    };

                                    return execute(
                                            new QueryInformation(writeInfo.getTraceHeaders(), writeInfo.getOperationHeaders()),
                                            sqlDefinition,
                                            query,
                                            updateParams)
                                            .whenComplete((result, ex) -> {
                                                if (ex == null) {
                                                    msgs.forEach(m -> successResults.add(
                                                            new WriteManyResultItem(new SQLWriteResult(m.getData()), null)));
                                                } else {
                                                    msgs.forEach(m -> failedResults.add(
                                                            new WriteManyResultItem(new SQLWriteResult(m.getData()), (Exception) ex)));
                                                }
                                            });
                                }).toArray((IntFunction<CompletableFuture<?>[]>) value ->
                                new CompletableFuture[msgsChunks.size()]))
                .handle((r, ex) -> {
                    if (null == ex) {
                        log.debug("Completed all individual writes");
                    } else {
                        log.error("Exception happened during writeMany {}", ex::getMessage);
                    }

                    return new WriteManyResult(failedResults, successResults);
                });
    }
}
