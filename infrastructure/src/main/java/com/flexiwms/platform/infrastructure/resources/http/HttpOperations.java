package com.flexiwms.platform.infrastructure.resources.http;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.MutualTlsAuthentication;
import com.flexiwms.platform.infrastructure.authentication.TlsAuthentication;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.OperationInformation;
import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import com.flexiwms.platform.infrastructure.utils.SSLUtil;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Headers;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

final class HttpOperations implements ResourceOperations {

    private static final String LOCALHOST = "localhost";
    private static final Logger log = LogManager.getLogger(HttpOperations.class);
    private static final ConcurrentHashMap<String, OkHttpClient> clientsCache;

    static {
        clientsCache = new ConcurrentHashMap<>();
    }

    private static OkHttpClient createClient(final HttpDefinition httpDefinition) {
        final var clientBuilder =
                new OkHttpClient
                        .Builder()
                        .readTimeout(Duration.of(httpDefinition.getReadTimeoutMs(), ChronoUnit.MILLIS))
                        .callTimeout(Duration.of(httpDefinition.getTimeoutMs(), ChronoUnit.MILLIS));

        if (httpDefinition.getHost().equals(LOCALHOST) || !httpDefinition.validateHostName()) {
            clientBuilder.hostnameVerifier((hostname, session) -> true);
        }

        setupAuthentication(httpDefinition, clientBuilder);
        return clientBuilder.build();
    }

    private static void setupAuthentication(final HttpDefinition httpDefinition,
                                            final OkHttpClient.Builder clientBuilder) {

        final var auth = httpDefinition.getAuthentication();
        if (Strings.isNullOrEmpty(auth)) {
            return;
        }

        final var authentication = Settings.getInstance().getAuthentication(auth);
        switch (authentication.getType()) {
            case TLS:
                final var tlsPair = SSLUtil.setupTLSSocketFactory((TlsAuthentication) authentication);
                clientBuilder.sslSocketFactory(tlsPair.getSSLSocketFactory(), tlsPair.getX509TrustManager());
                break;

            case MUTUAL_TLS:
                final var mTlsPair = SSLUtil.setupMTLSSocketFactory((MutualTlsAuthentication) authentication);
                clientBuilder.sslSocketFactory(mTlsPair.getSSLSocketFactory(), mTlsPair.getX509TrustManager());
                break;

            default:
                throw new NonTransientException(authentication.getType() + " authentication is not supported for http calls");
        }
    }

    private static OkHttpClient getClient(final HttpDefinition httpDefinition) {
        return clientsCache.computeIfAbsent(httpDefinition.getHost(), host -> {
            log.debug("Creating new http client for host-{}", () -> host);
            return createClient(httpDefinition);
        });
    }

    private CompletableFuture<HttpRequestResult> makeRequest(final OkHttpClient client,
                                                             final Request request) {

        final var result = new CompletableFuture<Response>();
        client
                .newCall(request)
                .enqueue(new Callback() {
                    @Override
                    public void onFailure(@NotNull final Call call, @NotNull final IOException ex) {
                        result.completeExceptionally(ex);
                    }

                    @Override
                    public void onResponse(@NotNull final Call call, @NotNull final Response response) {
                        result.complete(response);
                    }
                });

        final var context = Tracer.followOrStartSpan();
        return result.handle((Response response, Throwable throwable) -> {
            try {
                context.apply();
                if (throwable != null) {
                    log.warn(
                            "Unsuccessful response received for request url: {}, exception message: {}, exception cause: {}",
                            request::url,
                            throwable::getMessage,
                            throwable::getCause
                    );
                    throw HTTPExceptionUtils.getException(
                            throwable,
                            request.url().toString()
                    );
                } else {
                    final var body = response.body();
                    final var data = body == null ? new byte[0] : body.bytes();
                    if (response.isSuccessful()) {
                        return new HttpRequestResult(
                                response.code(),
                                makeIncomingHeaders(response.headers()),
                                data
                        );
                    } else {
                        log.warn(
                                "Unsuccessful response received for request url: {}, response code: {}, response message: {}, body: {}",
                                request::url,
                                response::code,
                                response::message,
                                () -> new String(data)
                        );
                        throw HTTPExceptionUtils.getException(
                                response,
                                request.url().toString(),
                                data
                        );
                    }
                }
            } catch (final IOException exception) {
                log.error("Http operation can not be completed. {}", exception::getMessage);
                throw HTTPExceptionUtils.getException(
                        exception,
                        request.url().toString()
                );
            } finally {
                context.dispose();
            }
        });
    }

    private Headers makeOutgoingHeaders(final OperationInformation operationInfo,
                                        final HttpDefinition httpDefinition,
                                        final Message message) {

        final var traceableMessage = new HttpTraceableMessage();
        Optional
                .ofNullable(message)
                .ifPresent(m -> traceableMessage.extractHeadersFromMessage(
                        m,
                        operationInfo.getTraceHeaders(),
                        operationInfo.getOperationHeaders()
                ));

        final var stringHeaders = new HashMap<String, String>();
        for (final var v : traceableMessage.getHeaders().entrySet()) {
            stringHeaders.put(v.getKey(), v.getValue() == null ? null : v.getValue().toString());
        }

        stringHeaders.putAll(httpDefinition.getHeaders());
        return Headers.of(stringHeaders);
    }

    private Map<String, Object> makeIncomingHeaders(final Headers headers) {
        final var map = new HashMap<String, Object>();
        for (final var entry : headers.toMultimap().entrySet()) {
            final var key = entry.getKey();
            final var value = entry.getValue();
            map.put(key, value.size() == 1 ? value.get(0) : value);
        }

        return map;
    }

    private CompletableFuture<HttpRequestResult> makeRequest(final OperationInformation operationInfo,
                                                             final HttpDefinition httpDefinition,
                                                             final Message message) {

        final var request =
                new Request
                        .Builder()
                        .url(httpDefinition.getUri())
                        .method(httpDefinition.getMethod(), RequestBody.create(message.getData()))
                        .headers(makeOutgoingHeaders(operationInfo, httpDefinition, message))
                        .build();

        return makeRequest(getClient(httpDefinition), request);
    }

    private CompletableFuture<HttpRequestResult> makeRequest(final OperationInformation operationInfo,
                                                             final HttpDefinition httpDefinition) {

        final var request =
                new Request
                        .Builder()
                        .url(httpDefinition.getUri())
                        .headers(makeOutgoingHeaders(operationInfo, httpDefinition, null))
                        .build();

        return makeRequest(getClient(httpDefinition), request);
    }

    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition definition) {

        final var httpDefinition = (HttpDefinition) definition;
        final var method = HttpMethod.resolve(httpDefinition.getMethod());
        if (method != HttpMethod.GET && method != HttpMethod.OPTIONS) {
            final var error = "Requested HTTP method not supported for reads: " + method;
            log.error(error);
            return CompletableFuture.failedFuture(new NonTransientException(error));
        }

        return makeRequest(readInfo, httpDefinition).thenApply(HttpReadResult::new);
    }

    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition definition,
                                                final Message message) {

        final var httpDefinition = (HttpDefinition) definition;
        final var method = HttpMethod.resolve(httpDefinition.getMethod());
        if (method != HttpMethod.POST && method != HttpMethod.PUT && method != HttpMethod.DELETE) {
            final var error = "Requested HTTP method not supported for writes: " + method;
            log.error(error);
            return CompletableFuture.failedFuture(new NonTransientException(error));
        }

        return makeRequest(writeInfo, httpDefinition, message).thenApply(HttpWriteResult::new);
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation information,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        throw new UnsupportedOperationException("Consume is not implemented");
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo,
                                                        ResourceDefinition definition,
                                                        List<Message> messages) {

        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition definition) throws NonTransientException {

        throw new UnsupportedOperationException();
    }
}
