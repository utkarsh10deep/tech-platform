package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import com.flexiwms.platform.infrastructure.authentication.BasicAuthentication;
import com.flexiwms.platform.infrastructure.data.Message;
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
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryInformation;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.persistence.resources.PersistenceResource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import net.schmizz.keepalive.KeepAliveProvider;
import net.schmizz.sshj.DefaultConfig;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.sftp.SFTPClient;
import net.schmizz.sshj.transport.TransportException;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class SftpOperations implements PersistenceResource {

    private static final Logger log = LogManager.getLogger(SftpOperations.class);
    private static final ConcurrentHashMap<String, SFTPClient> sftpClientCache;
    private static final int KEEP_ALIVE_INTERVAL_IN_SECONDS = 60;

    static {
        sftpClientCache = new ConcurrentHashMap<>();
    }

    private static SFTPClient getClient(SftpDefinition definition) {
        if (!(definition.getAuthentication() instanceof BasicAuthentication auth)) {
            throw new NonTransientException(
                    String.format("Unsupported authentication type for SFTP, %s",
                            definition.getAuthentication().getType())
            );
        }

        var host = String.format("%s@%s", auth.getUserName(), definition.getHost());

        return sftpClientCache.computeIfAbsent(host, (String def) -> {
            SFTPClient sftpClient;

            log.debug("{} -> Creating a new sftp connection", definition::getIdentifier);

            try {
                var defaultConfig = new DefaultConfig();
                defaultConfig.setKeepAliveProvider(KeepAliveProvider.KEEP_ALIVE);

                var sshClient = new SSHClient(defaultConfig);
                sshClient.addHostKeyVerifier(new PromiscuousVerifier());

                sshClient.connect(definition.getResolvedHost(), definition.getResolvedPort());
                sshClient.getConnection().getKeepAlive()
                        .setKeepAliveInterval(KEEP_ALIVE_INTERVAL_IN_SECONDS);

                sshClient.authPassword(
                        auth.getUserName(),
                        Optional.ofNullable(auth.getPassword()).orElse("")
                );

                sftpClient = sshClient.newSFTPClient();
            } catch (Exception ex) {
                log.error("Failed to create the sftp client", ex);
                throw new NonTransientException("Failed to create the sftp client", ex);
            }

            return sftpClient;
        });
    }

    private void cleanupConnection(SftpDefinition definition) {
        if (!(definition.getAuthentication() instanceof BasicAuthentication auth)) {
            throw new NonTransientException(
                    String.format("Unsupported authentication type for SFTP, %s",
                            definition.getAuthentication().getType())
            );
        }

        var host = String.format("%s@%s", auth.getUserName(), definition.getHost());

        sftpClientCache.computeIfPresent(host, (String def, SFTPClient sftpClient) -> {
            try {
                sftpClient.close();
                return null;
            } catch (IOException ex) {
                log.error("Failed to close SFTP client for {}", definition.getIdentifier(), ex);
            }
            return sftpClient;
        });
    }

    @Override
    public CompletableFuture<ReadResult> read(ReadInformation readInfo, ResourceDefinition resourceDefinition) {
        var definition = (SftpDefinition) resourceDefinition;
        var client = getClient(definition);

        final var result = new CompletableFuture<ReadResult>();

        try {
            var destination = new SftpInMemoryDestination();
            client.get(definition.getFileName(), destination);

            var sftpReadResult = new SftpReadResult(
                    destination.getByteArray(),
                    readInfo.getTraceHeaders(),
                    readInfo.getOperationHeaders()
            );

            result.complete(sftpReadResult);
        } catch (TransportException ex) {
            log.error("Exception occurred with SFTP connection", ex);
            cleanupConnection(definition);
            result.completeExceptionally(new TransientException(ex));
        } catch (IOException ex) {
            log.error("Failed to get the file {} from host {}", definition.getFileName(), definition.getIdentifier());
            result.completeExceptionally(new NonTransientException(ex));
        }

        return result;
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(ReadInformation readInfo, ResourceDefinition resourceDefinition) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<WriteResult> write(WriteInformation writeInfo,
                                                ResourceDefinition resourceDefinition,
                                                Message message) {

        var definition = (SftpDefinition) resourceDefinition;
        var client = getClient(definition);

        final var result = new CompletableFuture<WriteResult>();

        try {
            var source = new SftpInMemorySource(message.getData());
            client.put(source, definition.getFileName());
            result.complete(new SftpWriteResult());
        } catch (TransportException ex) {
            log.error("Exception occurred with SFTP connection", ex);
            cleanupConnection(definition);
            result.completeExceptionally(new TransientException(ex));
        } catch (IOException ex) {
            log.error("Failed to upload the file {} to host {}", definition.getFileName(), definition.getIdentifier());
            result.completeExceptionally(new NonTransientException(ex));
        }

        return result;
    }

    @Override
    public ConsumeToken consume(ConsumeInformation information,
                                ResourceDefinition resourceDefinition,
                                Function<Message, CompletableFuture<ConsumeResult>> consumer) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo,
                                                        ResourceDefinition definition,
                                                        List<Message> messages) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<QueryResult> execute(QueryInformation queryInfo,
                                                  ResourceDefinition resourceDefinition,
                                                  String query,
                                                  Object queryParameters,
                                                  Map<String, Object> additionalParameters) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<QueryResult> execute(QueryInformation queryInfo,
                                                  ResourceDefinition resourceDefinition,
                                                  String query,
                                                  Map<String, Object> queryParameters) {
        throw new UnsupportedOperationException();
    }
}
