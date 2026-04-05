package com.flexiwms.core.handlers.data;

import com.flexiwms.core.adapters.DataAdapter;

public record HandlerProperties<D,H>(String source, String sink, Class<D> decoded, Class<H> handled, DataAdapter sourceAdapter, DataAdapter sinkAdapter) {
}
