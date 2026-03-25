package com.flexiwms.platform.infrastructure.function;

import java.util.function.Predicate;

@FunctionalInterface
public interface SerializablePredicate<T> extends Predicate<T> {
}
