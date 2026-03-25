package com.flexiwms.platform.infrastructure.resources;

import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import com.flexiwms.platform.infrastructure.operation.consume.CompletionBehavior;

import java.util.Map;
import java.util.Optional;

public interface ConsumableDefinition extends ResourceDefinition {
    boolean isArchivalEnabled();
    String getArchivalSink();
    boolean consumeAsync();
    CheckpointBehavior getCheckpointBehavior();
    int getCheckpointFrequency();
    CompletionBehavior getCompletionBehavior();
    String getSelector();
    Map<String, String> getStaticHeaders();
    Optional<String> getReplayDestination();
}
