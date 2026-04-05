package com.flexiwms.core.adapters.parser.schema;

import java.util.List;

public class XMLSchema {

    private final String delimiter;
    private final List<FieldDescriptor> mappings;
    private final String maxSize;
    private final FormatType outgoingFormat;
    private final FormatType incomingFormat;

    public XMLSchema(List<FieldDescriptor> mappings,
                     String delimiter,
                     String maxSize,
                     String outgoingFormat,
                     String incomingFormat) {

        this.mappings = mappings;
        this.delimiter = delimiter;
        this.maxSize = maxSize;

        if (outgoingFormat == null) {
            this.outgoingFormat = FormatType.DELIMITED;
        } else {
            this.outgoingFormat = FormatType.getFormatType(outgoingFormat);
        }

        if (incomingFormat == null) {
            this.incomingFormat = FormatType.DELIMITED;
        } else {
            this.incomingFormat = FormatType.getFormatType(incomingFormat);
        }
    }

    public FormatType getOutgoingFormat() {
        return outgoingFormat;
    }

    public FormatType getIncomingFormat() {
        return incomingFormat;
    }

    public String getDelimiter() {
        return delimiter;
    }

    public String getDelimiterForRegex() {
        return "\\" + delimiter;
    }

    public List<FieldDescriptor> getMappings() {
        return mappings;
    }

    public String getMaxSize() {
        return maxSize;
    }
}
