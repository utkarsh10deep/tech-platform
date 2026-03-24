package com.flexiwms.platform.infrastructure.sysinfo;


import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.metrics.MetricsConfig;
import com.flexiwms.platform.infrastructure.utils.DependencyUtil;
import com.flexiwms.platform.infrastructure.utils.DependencyUtil.PomInfo;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SysInfoApiResponse {

    private static Map<String, List<PomInfo>> dependenciesCache = new HashMap<>();
    private static final Settings settings = Settings.getInstance();
    private static final String MESSAGE_WITHOUT_PATH = "Path is mandatory. Please provide path which has jar files. i.e /opt/app/.";
    private static final String MESSAGE_WITHOUT_DEPENDENCIES = "User has provided incorrect path or path doesn't have any dependencies.";

    private SysInfoApiResponse() {
        throw new IllegalStateException("Utility class");
    }

    public static String getSysInfoResponse(URI uri) {
        var path = "";
        if (uri.getQuery() == null) {
            return JsonHelper.getInstance().serializeToString(new SysInfoResponseIncorrect(MESSAGE_WITHOUT_PATH));
        }

        var str = uri.getQuery().split("=");
        if (str.length < 2) {
            return JsonHelper.getInstance().serializeToString(new SysInfoResponseIncorrect(MESSAGE_WITHOUT_DEPENDENCIES));
        }

        path = str[1];
        if (!dependenciesCache.containsKey(path)) {
            dependenciesCache.put(path, DependencyUtil.getAndPrintDependencyVersions(path));
        }

        if (dependenciesCache.get(path).size() > 0) {
            return JsonHelper.getInstance().serializeToString(new SysInfoResponse(dependenciesCache.get(path)));
        } else {
            return JsonHelper.getInstance().serializeToString(new SysInfoResponseIncorrect(MESSAGE_WITHOUT_DEPENDENCIES));
        }
    }

    public static class SysInfoResponse {
        private String appName;
        private String hostName;
        private String ipAddress;
        private MetricsConfig metricsConfig;
        private List<PomInfo> dependencies;

        public SysInfoResponse(List<PomInfo> dependencies) {
            this.appName = settings.getAppName();
            this.hostName = settings.getHostName();
            this.ipAddress = settings.getIPAddress();
            this.metricsConfig = settings.getMetricsConfig();
            this.dependencies = dependencies;
        }

        public String getAppName() {
            return appName;
        }

        public String getHostName() {
            return hostName;
        }

        public String getIpAddress() {
            return ipAddress;
        }

        public MetricsConfig getMetricsConfig() {
            return metricsConfig;
        }

        public List<PomInfo> getDependencies() {
            return dependencies;
        }
    }

    public static class SysInfoResponseIncorrect {
        private String message;

        public SysInfoResponseIncorrect(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }
    }
}
