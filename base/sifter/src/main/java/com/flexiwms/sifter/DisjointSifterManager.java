package com.flexiwms.sifter;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.sifter.config.SifterConfig;
import com.flexiwms.sifter.config.DestinationSink;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;

/**
 * This is responsible for handling multiple consume pipelines to enable parallel message processing from the source.
 * It creates separate pipelines for each sink while utilizing the same source.
 * The manager applies the filter defined in the destination sink as a selector for the source, along with any property overrides.
 * It ensures the creation and execution of these pipelines in parallel.
 * This approach offers more robust, faster, and parallel processing but requires additional resources.
 * For a solution with lower resource constraints, refer to {@link UnifiedSifter}.
 */
public class DisjointSifterManager extends Sifter {

    private static final Logger log = LogManager.getLogger(DisjointSifterManager.class);

    private final SifterConfig sifterConfig;
    private final Map<String, DisjointSifter> disjointSifterHandlers = new HashMap<>();

    /**
     * Constructs a new DisjointSifterManager.
     * Creates multiple {@link DisjointSifter} per sink after validating the sifter config
     */
    DisjointSifterManager(SifterConfig sifterConfig) {
        super("disjoint_sifter_manager", sifterConfig);
        this.sifterConfig = sifterConfig;

        this.sifterConfig.getSinksConfigs().forEach(destinationSink -> {
            try {
                log.debug("validating sink configs: {}", destinationSink);
                destinationSink.validate(sifterConfig.getSourceWithoutAppendedSelector());

                var handlerName = destinationSink.getHandlerName();
                var source = destinationSink.appendConditionalPropertiesToSource(
                        this.sifterConfig.getSourceConfigs()
                );

                log.debug("creating disjoint sifter with name {}", handlerName);

                var disjointSifterHandler = new DisjointSifter(
                        handlerName,
                        sifterConfig,
                        source,
                        destinationSink.getSinkAsResourceDefinition(),
                        destinationSink.getWriteRetryPolicy()
                );

                this.disjointSifterHandlers.put(handlerName, disjointSifterHandler);

            } catch (URISyntaxException e) {
                throw new NonTransientException(e);
            }
        });
    }

    /**
     * This method runs all the disjoint sifter handlers.
     * It iterates over the disjointSifterHandlers map and
     * clones the consumeProperties for each handler.
     * Then it tries to run the handler with the cloned properties.
     * If an exception is thrown, it logs the error.
     *
     * @param consumeProperties the properties to consume
     */
    @Override
    void run(ConsumeProperties consumeProperties) {
        this.disjointSifterHandlers.forEach((String name, DisjointSifter disjointSifter) -> {
            var disjointConsumeProperties = new ConsumeProperties(consumeProperties, name);
            try {
                log.debug("starting handler {}", name);
                disjointSifter.run(disjointConsumeProperties);
            } catch (Exception ex) {
                log.error(
                        "Failed to run pipeline {} for source {} and sink {}",
                        name,
                        disjointSifter.getSource(),
                        disjointSifter.getSink(),
                        ex
                );
            }
        });
    }
}
