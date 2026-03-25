package com.flexiwms.platform.infrastructure.operation.consume;

import java.util.function.Predicate;

@FunctionalInterface
public interface PropertiesHeader extends Predicate<String> {
}
