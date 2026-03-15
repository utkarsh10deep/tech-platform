package com.flexiwms.platform.infrastructure.operation.write;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

final class WriteWrapper {
    private Supplier<CompletableFuture<WriteResult>> writer;

    WriteWrapper() {

    }

    Supplier<CompletableFuture<WriteResult>> getWriter() {
        return writer;
    }

    void setWriter(Supplier<CompletableFuture<WriteResult>> writer) {
        this.writer = writer;
    }
}
