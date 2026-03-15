package com.flexiwms.platform.infrastructure.operation.write;

public class WriteManyResultItem {

    private WriteResult writeResult;
    private Exception exception;

    public WriteManyResultItem(WriteResult writeResult, Exception exception) {
        this.writeResult = writeResult;
        this.exception = exception;
    }

    public WriteResult getWriteManyResultItem() {
        return writeResult;
    }

    public Exception getException() {
        return exception;
    }
}
