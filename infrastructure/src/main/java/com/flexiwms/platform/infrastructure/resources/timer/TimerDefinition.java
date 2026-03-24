package com.flexiwms.platform.infrastructure.resources.timer;

import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;

import java.util.Objects;
import java.util.Optional;

public final class TimerDefinition extends ConsumableResourceDefinition {

    private static String Timer = "timer";

    static {
        ResourceRegistry.registerOperation(TimerDefinition.class, TimerOperations::new);
    }

    private long initialDelayMilliseconds;
    private long periodMilliseconds;

    private TimerDefinition(long initialDelayMilliseconds, long periodMilliseconds, boolean consumeAsync) {
        super(consumeAsync);
        this.initialDelayMilliseconds = initialDelayMilliseconds;
        this.periodMilliseconds = periodMilliseconds;
    }

    public static ResourceDefinition parse(String uri) {
        final var parameters = ResourceUtil.extractParameters(uri);
        final var delay = parameters.get("delay");
        final var period = parameters.get("period");
        final var consumeAsync = Optional.ofNullable(parameters.remove("consumeasync"))
                .map(Boolean::parseBoolean)
                .orElse(true);
        final var staticHeaders = extractStaticHeadersFromUri(parameters);

        var timerDefinition = new TimerDefinition(Long.parseLong(delay), Long.parseLong(period), consumeAsync);
        timerDefinition.setStaticHeaders(staticHeaders);
        return timerDefinition;
    }

    @Override
    public String getIdentifier() {
        return Timer;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    @Override
    public String getScheme() {
        return getIdentifier();
    }

    @Override
    public String getUri() {
        return String.format("timer://timer?delay=%d&period=%d", initialDelayMilliseconds, periodMilliseconds);
    }

    public long getInitialDelayMilliseconds() {
        return initialDelayMilliseconds;
    }

    public long getPeriodMilliseconds() {
        return periodMilliseconds;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        TimerDefinition that = (TimerDefinition) o;
        return initialDelayMilliseconds == that.initialDelayMilliseconds
                && periodMilliseconds == that.periodMilliseconds;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), initialDelayMilliseconds, periodMilliseconds);
    }
}
