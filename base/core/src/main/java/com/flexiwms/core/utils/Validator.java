package com.flexiwms.core.utils;

import java.util.function.Predicate;
import java.util.function.Supplier;

public class Validator<TestObject> {

    private Predicate<TestObject> predicate;
    private Supplier<String> exception;

    public Validator() {
    }

    public Validator(Predicate<TestObject> predicate, Supplier<String> exception) {
        this.predicate = predicate;
        this.exception = exception;
    }

    public Predicate<TestObject> getPredicate() {
        return predicate;
    }

    public Validator<TestObject> setPredicate(Predicate<TestObject> predicate) {
        this.predicate = predicate;
        return this;
    }

    public Supplier<String> getException() {
        return exception;
    }

    public Validator<TestObject> setException(Supplier<String> exception) {
        this.exception = exception;
        return this;
    }
}
