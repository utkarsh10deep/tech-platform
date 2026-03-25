package com.flexiwms.platform.infrastructure.sysinfo;

public class UpdateLogLevelApiRequest {
    private String loggerName;

    public void setLoggerName(String loggerName) {
        this.loggerName = loggerName;
    }

    public String getLogLevel() {
        return logLevel;
    }

    public void setLogLevel(String logLevel) {
        this.logLevel = logLevel;
    }

    private String logLevel;

    public String getLoggerName() {
        return loggerName;
    }
}
