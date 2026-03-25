package com.flexiwms.platform.infrastructure.operation;

public class OperationConstants {

    public static final String DECODE = "Decode";

    public static final String HANDLE = "Handle";

    public static final String INTERPRET = "Interpret";

    public static final String WRITE = "Write";

    public static final String BOOKMARK = "Bookmark";

    public static final String SINGLE_STAGE = "SingleStage";

    public static final String WRITER_GROUP = "Writer";

    public static final String CERTIFICATE_VALIDATOR = "CertificateValidator";

    public static final String CERTIFICATE_DAYS_UNTIL_EXPIRY = "CertificateTTLInDays";

    public static final String WRITER_ELAPSED_TIME = "WriteElapsedTime";

    public static final String CONSUMER_GROUP = "Consumer";

    public static final String DECODE_ELAPSED_TIME = "DecodeElapsedTime";

    public static final String HANDLE_ELAPSED_TIME = "HandleElapsedTime";

    public static final String INTERPRET_ELAPSED_TIME = "InterpretElapsedTime";

    public static final String TOTAL_ELAPSED_TIME = "TotalElapsedTime";

    public static final String READER_GROUP = "Reader";

    public static final String READER_MANY_GROUP = "ReaderMany";

    public static final String READ_ELAPSED_TIME = "ReadElapsedTime";

    public static final String READ_MANY_ELAPSED_TIME = "ReadManyElapsedTime";

    public static final String QUERIES_GROUP = "Queries";

    public static final String QUERIES_ELAPSED_TIME = "QueryElapsedTime";

    public static final String DEAD_LETTER_FAILURE = "DeadLetterFailure";

    public static final String WRITE_OPERATION_FAILURE = "WriteOperationFailure";

    public static final String PIPELINE_ABORTED_FAILURE = "PipelineAbortedFailure";

    public static final String PREPROCESSING_FAILURE = "PreProcessingFailure";

    public static final String OPERATION_FAILURE = "OperationFailure";

    public static final String START_TIME = "startTime";

    private OperationConstants() {
        throw new UnsupportedOperationException("Static member Utility class, can't be instantiated");
    }
}
