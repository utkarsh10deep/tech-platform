package com.flexiwms.platform.infrastructure.operation.consume;

import java.util.function.Predicate;

@FunctionalInterface
public interface PropagatableHeader extends Predicate<String> {
}
