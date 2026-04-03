package com.flexiWMS.common.utils;

public class Constants {

    private Constants() {}

    protected static final String[] WMSStandardHeaders = {
            "eventType",
            "messageId",
            "correlationId",
            "msgTimestamp",
            "facilityNum",
            "facilityCountryCode",
            "version",
            "heartbeatInd",
            "FWMS-eventType",
            "FWMS-messageId",
            "FWMS-correlationId",
            "FWMS-msgTimestamp",
            "FWMS-facilityNum",
            "FWMS-facilityCountryCode"
    };

    protected static final String[] DefaultHttpHeaders = {
            "Content-Type",
            "Content-Length",
            "Host",
            "User-Agent",
            "Accept",
            "Accept-Encoding",
            "Connection"
    };
}
