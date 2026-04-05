package com.flexiwms.platform.infrastructure.sideaccess.common;


import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.SideAccessMessageFetchException;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.flexiwms.platform.infrastructure.sideaccess.common.Constants.PLATFORM_HTTP_REPLAY_HEADER_KEYS;
import static com.flexiwms.platform.infrastructure.sideaccess.common.Constants.PLATFORM_HTTP_REPLAY_HEADER_VALUES;

public class KeyValuePreserver {

    private final List<String> headerKeys;
    private final List<String> headerValues;

    private KeyValuePreserver() {
        headerKeys = new ArrayList<>();
        headerValues = new ArrayList<>();
    }

    private KeyValuePreserver(WriteResult writeResult) {
        String headerKeysJson = (String) writeResult.getMetadata().get(PLATFORM_HTTP_REPLAY_HEADER_KEYS);
        String headerValuesJson = (String) writeResult.getMetadata().get(PLATFORM_HTTP_REPLAY_HEADER_VALUES);

        this.headerKeys = JsonHelper.getInstance().deserializeAsList(String.class, headerKeysJson);
        this.headerValues = JsonHelper.getInstance().deserializeAsList(String.class, headerValuesJson);

        if (headerValues.size() != headerKeys.size()) {
            throw new SideAccessMessageFetchException("Number of header keys and values do not match");
        }
    }

    public static class Encoder {
        private final KeyValuePreserver preserver;

        public Encoder() {
            preserver = new KeyValuePreserver();
        }

        public void addKeyValue(String key, String value) {
            preserver.headerKeys.add(key);
            preserver.headerValues.add(value);
        }

        public void injectToMessageForHttpTransfer(Message m) {
            m.addMetadata(
                    PLATFORM_HTTP_REPLAY_HEADER_KEYS,
                    JsonHelper.getInstance().serializeToString(preserver.headerKeys));

            m.addMetadata(
                    PLATFORM_HTTP_REPLAY_HEADER_VALUES,
                    JsonHelper.getInstance().serializeToString(preserver.headerValues));
        }
    }

    public static class Decoder {
        private final KeyValuePreserver preserver;

        public Decoder(WriteResult writeResult) {
            preserver = new KeyValuePreserver(writeResult);
        }

        public Map<String, Object> getAsMap() {
            HashMap<String, Object> resultMap = new HashMap<>();
            for (int i = 0; i < preserver.headerKeys.size(); i++) {
                resultMap.put(preserver.headerKeys.get(i), preserver.headerValues.get(i));
            }
            return resultMap;
        }
    }
}
