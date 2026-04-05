package com.flexiwms.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flexiwms.common.filechangelistener.FileChangeObserver;
import com.flexiwms.platform.infrastructure.config.Configs;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.typesafe.config.Config;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Consumer;

public class ConfigChangeObserver implements FileChangeObserver {

    private static final Logger log = LogManager.getLogger(ConfigChangeObserver.class);
    private static final String CONFIG_RESOLUTION = "configResolution";
    private static final String RESOLVED = "resolved";
    private final File file;
    private final Map<String, Consumer<Object>> nodesMappedToCallBackUpdate;
    private Config currentConfig;

    public ConfigChangeObserver(final String file, final Map<String, Consumer<Object>> nodesMappedToCallBackUpdate) {
        this.file = new File(file);
        this.nodesMappedToCallBackUpdate = nodesMappedToCallBackUpdate;
        this.currentConfig = Configs.newBuilder().withProperties(loadJsonFile(this.file.getPath())).build();
    }

    @Override
    public void onFileUpdated() {
        log.info("Config updated with new values");
        var updatedConfig = Configs.newBuilder().withProperties(loadJsonFile(file.getPath())).build();
        if (nodesMappedToCallBackUpdate != null) {
            nodesMappedToCallBackUpdate.forEach((String x, Consumer<Object> y) -> {
                if (currentConfig.hasPath(x)) {
                    updateConfig(x, y, updatedConfig);
                }
            });
        } else {
            CommonConfig.reloadWith(updatedConfig, null);
        }
    }

    private void updateConfig(String node, Consumer<Object> value, Config config) {
        log.trace("{} has changed from {} to {}", node, currentConfig.getValue(node), config.getValue(node));
        currentConfig = currentConfig.withValue(node, config.getValue(node));
        CommonConfig.reloadWith(currentConfig, node);
        Object element = config.getAnyRef(node);
        if (element instanceof List) {
            Object elementType = config.getList(node).get(0).unwrapped();
            if (elementType instanceof String) {
                executeCallBack(value, config.getStringList(node));
            } else if (elementType instanceof Integer) {
                executeCallBack(value, config.getIntList(node));
            } else {
                executeCallBack(value, config.getBooleanList(node));
            }
        } else if (element instanceof String) {
            executeCallBack(value, config.getString(node));
        } else if (element instanceof Integer) {
            executeCallBack(value, config.getInt(node));
        } else {
            executeCallBack(value, config.getBoolean(node));
        }
    }

    private static Properties loadJsonFile(final String filePath) {
        try {
            log.info("Loading json config file-{}", () -> filePath);
            final var configs = new Properties();
            final JsonNode jsonNode = new ObjectMapper().readTree(new File(filePath));
            final var rootNode = jsonNode.get(CONFIG_RESOLUTION).get(RESOLVED);
            rootNode.fields().forEachRemaining((Map.Entry<String, JsonNode> x) ->
                    configs.setProperty(x.getKey(), x.getValue().asText()));
            return configs;
        } catch (final IOException ex) {
            throw new NonTransientException("Unable to load configuration from file=" + filePath, ex);
        }
    }

    private <T> void executeCallBack(Consumer<T> consumer, T value) {
        consumer.accept(value);
    }

    @Override
    public File fileToListen() {
        return this.file;
    }
}
