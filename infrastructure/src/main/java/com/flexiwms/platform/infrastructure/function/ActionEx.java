package com.flexiwms.platform.infrastructure.function;

@FunctionalInterface
public interface ActionEx<Ex extends Throwable> {
    ActionEx<Throwable> NOTHING = () -> {
    };

    void invoke() throws Ex;
}
