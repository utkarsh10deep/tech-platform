package com.flexiwms.platform.infrastructure.function;

@FunctionalInterface
public interface Action {
    Action NOTHING = () -> {
    };

    void invoke();
}
