package com.flexiwms.platform.infrastructure.resources;

import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import com.flexiwms.platform.infrastructure.operation.consume.CompletionBehavior;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public abstract class ConsumableResourceDefinition implements ConsumableDefinition{
    private static final String STATIC_HEADERS = "staticHeaders";
    private static final String ROW_DELIMITER = ";;";
    private static final String PAIR_DELIMITER = "::";

    private boolean consumeAsync;
    private final boolean isArchivalEnabled;
    private final String archivalSink;
    private CheckpointBehavior checkpointBehavior = CheckpointBehavior.AUTO;
    private CompletionBehavior completionBehavior = CompletionBehavior.AUTO;
    private int checkpointFrequency = 1000;
    private String selector;
    private Map<String, String> staticHeaders = new HashMap<>();

    protected ConsumableResourceDefinition(boolean consumeAsync) {
        this(consumeAsync, false, null);
    }

    protected ConsumableResourceDefinition(boolean consumeAsync, boolean isArchivalEnabled, String archivalSink) {
        this.consumeAsync = consumeAsync;
        this.isArchivalEnabled = isArchivalEnabled;

        if(archivalSink == null || archivalSink.isEmpty()) {
            if(this.isArchivalEnabled) {
                throw new IllegalArgumentException("Archival sink must be provided because archival is enabled.");
            } else {
                this.archivalSink = null;
            }
        } else {
            if(archivalSink.charAt(0) != '[' || archivalSink.charAt(archivalSink.length() - 1) != ']') {
                throw new IllegalArgumentException("Archival sink must be enclosed in square brackets.");
            }
            this.archivalSink = archivalSink.substring(1, archivalSink.length() - 1);
            try {
                ResourceFactory.parse(this.archivalSink);
            } catch (Exception e) {
                throw new IllegalArgumentException("Archival sink must be a valid resource URI.");
            }
        }
    }

    public static Map<String,String> extractStaticHeadersFromUri(Map<String,String> parameters) {
        final var rawHeaders = Optional.ofNullable(parameters.remove(STATIC_HEADERS)).orElse("");
        return ResourceUtil.delimitedParameterToMap(ROW_DELIMITER, PAIR_DELIMITER, rawHeaders);
    }

    public static Map<String,String> extractStaticHeadersFromUri(ResourceUtil.ParsedResourceDefinition parameters) {
        final var rawHeaders = parameters.getStringOrDefault(STATIC_HEADERS, "");
        return ResourceUtil.delimitedParameterToMap(ROW_DELIMITER, PAIR_DELIMITER, rawHeaders);
    }

    @Override
    public boolean consumeAsync() {
        return consumeAsync;
    }

    public ConsumableResourceDefinition setConsumeAsync(boolean consumeAsync) {
        this.consumeAsync = consumeAsync;
        return this;
    }

    @Override
    public String getArchivalSink() {
        return archivalSink;
    }
    @Override
    public boolean isArchivalEnabled() {
        return isArchivalEnabled;
    }
    @Override
    public CheckpointBehavior getCheckpointBehavior() {
        return checkpointBehavior;
    }
    public ConsumableResourceDefinition setCheckpointBehavior(CheckpointBehavior checkpointBehavior) {
        this.checkpointBehavior = checkpointBehavior;
        return this;
    }
    @Override
    public int getCheckpointFrequency() {
        return checkpointFrequency;
    }

    public ConsumableResourceDefinition setCheckpointFrequency(int checkpointFrequency) {
        this.checkpointFrequency = checkpointFrequency;
        return this;
    }
    @Override
    public CompletionBehavior getCompletionBehavior() {
        return completionBehavior;
    }

    public ConsumableResourceDefinition setCompletionBehavior(CompletionBehavior completionBehavior) {
        this.completionBehavior = completionBehavior;
        return this;
    }
    @Override
    public String getSelector() {
        return selector;
    }
    public ConsumableResourceDefinition setSelector(String selector) {
        this.selector = selector;
        return this;
    }
    @Override
    public Map<String, String> getStaticHeaders() {
        return staticHeaders;
    }
    public ConsumableResourceDefinition setStaticHeaders(Map<String, String> staticHeaders) {
        this.staticHeaders = staticHeaders;
        return this;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ConsumableResourceDefinition)) return false;
        if (!super.equals(o)) return false;

        ConsumableResourceDefinition that = (ConsumableResourceDefinition) o;

        if (consumeAsync != that.consumeAsync) return false;
        if (isArchivalEnabled != that.isArchivalEnabled) return false;
        if (checkpointFrequency != that.checkpointFrequency) return false;
        if (!archivalSink.equals(that.archivalSink)) return false;
        if (checkpointBehavior != that.checkpointBehavior) return false;
        if (completionBehavior != that.completionBehavior) return false;
        if (!Objects.equals(selector, that.selector)) return false;
        return staticHeaders.equals(that.staticHeaders);
    }

    @Override
    public int hashCode() {
        int result = super.hashCode();
        result = 31 * result + (consumeAsync ? 1 : 0);
        result = 31 * result + (isArchivalEnabled ? 1 : 0);
        result = 31 * result + archivalSink.hashCode();
        result = 31 * result + checkpointBehavior.hashCode();
        result = 31 * result + completionBehavior.hashCode();
        result = 31 * result + (selector != null ? selector.hashCode() : 0);
        result = 31 * result + staticHeaders.hashCode();
        return result;
    }

}
