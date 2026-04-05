package com.flexiwms.platform.infrastructure;

import com.flexiwms.platform.infrastructure.authentication.Authentication;
import com.flexiwms.platform.infrastructure.metrics.MetricsConfig;
import com.flexiwms.platform.infrastructure.operation.consume.FailureBehavior;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;
import com.flexiwms.platform.infrastructure.utils.IsolationBoundaryTag;
import com.flexiwms.platform.infrastructure.utils.ObjectPoolSettings;

import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class Settings {

    private static final String APP_NAME = "appName";
    public static final String ISOLATION_BOUNDARY_TAG = "ISOLATION_BOUNDARY_TAG";

    public static Settings instance = new Settings();

    private final RuntimeMXBean runtime = ManagementFactory.getRuntimeMXBean();
    private final String appName;
    private final Map<String, Authentication> authentications;
    private Function<String, Optional<String>> hostLookup;
    private Function<String, Optional<String>> configLookup;
    private InetAddress localHostProperties;
    private MetricsConfig metricsConfig = new MetricsConfig(false);
    private ObjectPoolSettings objectPoolSettings;
    private FailureBehavior defaultFailureBehavior = FailureBehavior.LOG_AND_CONTINUE;
    private int deadLetterRetryLimit = 10;
    private long deadLetterRetryMillis = 5000;
    private ResourceDefinition defaultDeadLetterSink;
    private IsolationBoundaryTag isolationBoundaryTag;
    private boolean isShutdownInitiated = false;
    private boolean useJackson = true;

    private Settings() {
        this.appName = EnvironmentUtils.getSystemPropertyWithFallback(String.class, APP_NAME, "Platform_Default_AppName");

        try {
            this.localHostProperties = InetAddress.getLocalHost();
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }

        this.hostLookup = (String x) -> Optional.empty();
        this.configLookup = (String x) -> Optional.empty();
        this.authentications = new HashMap<>();
        this.objectPoolSettings = new ObjectPoolSettings();
        this.isolationBoundaryTag = new IsolationBoundaryTag(ISOLATION_BOUNDARY_TAG, null);
    }

    public static Settings getInstance() {
        return instance;
    }

    public Settings setHostLookup(Function<String, Optional<String>> hostLookup) {
        this.hostLookup = hostLookup;
        return this;
    }

    public String getHostLookup(final String key) {
        return hostLookup.apply(key).orElseGet(() -> getConfigLookup(key).orElse(key));
    }

    public Settings setConfigLookup(Function<String, Optional<String>> configLookup) {
        this.configLookup = configLookup;
        return this;
    }

    public Optional<String> getConfigLookup(final String key) {
        return configLookup.apply(key);
    }

    public Settings setAuthentication(final String authId, final Authentication authentication) {
        authentications.put(authId, authentication);
        return this;
    }

    public Authentication getAuthentication(final String authId) {
        return authentications.get(authId);
    }

    public final long getProcessId() {
        return this.runtime.getPid();
    }

    public final String getIPAddress() {
        return this.localHostProperties.getHostAddress();
    }

    public final String getHostName() {
        return this.localHostProperties.getHostName();
    }

    public final String getAppName() {
        return this.appName;
    }

    public MetricsConfig getMetricsConfig() {
        return metricsConfig;
    }

    public Settings setMetricsConfig(MetricsConfig metricsConfig) {
        this.metricsConfig = metricsConfig;
        return this;
    }

    public IsolationBoundaryTag getIsolationBoundaryTag() {
        return isolationBoundaryTag;
    }

    public Settings setIsolationBoundaryTag(IsolationBoundaryTag isolationBoundaryTag) {
        this.isolationBoundaryTag = isolationBoundaryTag;
        return this;
    }

    public FailureBehavior getDefaultFailureBehavior() {
        return defaultFailureBehavior;
    }

    public Settings setDefaultFailureBehavior(final FailureBehavior defaultFailureBehavior) {
        this.defaultFailureBehavior = defaultFailureBehavior;
        return this;
    }

    public ObjectPoolSettings getObjectPoolSettings() {
        return objectPoolSettings;
    }

    public Settings setObjectPoolSettings(ObjectPoolSettings objectPoolSettings) {
        this.objectPoolSettings = objectPoolSettings;
        return this;
    }

    public int getDeadLetterRetryLimit() {
        return deadLetterRetryLimit;
    }

    public Settings setDeadLetterRetryLimit(int deadLetterRetryLimit) {
        this.deadLetterRetryLimit = deadLetterRetryLimit;
        return this;
    }

    public long getDeadLetterRetryMillis() {
        return deadLetterRetryMillis;
    }

    public Settings setDeadLetterRetryMillis(long deadLetterRetryMillis) {
        this.deadLetterRetryMillis = deadLetterRetryMillis;
        return this;
    }

    public ResourceDefinition getDefaultDeadLetterSink() {
        return defaultDeadLetterSink;
    }

    public Settings setDefaultDeadLetterSink(String defaultDeadLetterSink) {
        this.defaultDeadLetterSink = ResourceFactory.parse(defaultDeadLetterSink);
        return this;
    }

    public boolean isShutdownInitiated() {
        return isShutdownInitiated;
    }

    public Settings setShutdownInitiated(boolean shutdownInitiated) {
        this.isShutdownInitiated = shutdownInitiated;
        return this;
    }

    public boolean isUseJackson() {
        return useJackson;
    }

    public Settings setUseJackson(boolean useJackson) {
        this.useJackson = useJackson;
        return this;
    }
}
