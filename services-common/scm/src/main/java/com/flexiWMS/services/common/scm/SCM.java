package com.flexiWMS.services.common.scm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Strings;
import com.google.common.collect.Streams;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

public class SCM {

    private static final Logger log = LogManager.getLogger(SCM.class);
    private static final String DOT = ".";
    private static final String JSON_FILE_EXTENSION = ".json";
    private static final String PROPERTIES_FILE_EXTENSION = ".properties";
    private static final String CONFIG_RESOLUTION = "configResolution";
    private static final String RESOLVED = "resolved";
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private SCM() {
    }

    public static Properties loadConfigs(final SCMSettings settings) {
        log.info("Loading configs from directory={} with load order={}", settings.getDirectory(), settings.getConfigTreeLoadOrder());
        final var configFileMap = buildConfigFilesMap(settings.getDirectory());
        final var configTree = loadConfigTree(configFileMap, settings.getConfigTreeLoadOrder());
        log.info("Completed loading configs from directory={} with load order={}", settings.getDirectory(), settings.getConfigTreeLoadOrder());
        return configTree;
    }

    private static Properties loadConfigTree(final Map<String, ConfigFile> configFileMap,
                                             final List<String> configTreeLoadOrder) {
        final var allConfigs = new Properties();
        if (configTreeLoadOrder.isEmpty()) {
            return allConfigs;
        }

        var parentPath = "";
        for (var currentNode : configTreeLoadOrder) {
            final var currentPath = Strings.isNullOrEmpty(parentPath)
                    ? currentNode
                    : parentPath + DOT + currentNode;
            final var configs = loadConfigs(configFileMap, currentPath, currentNode);
            allConfigs.putAll(configs);
            parentPath = currentPath;
        }

        return allConfigs;
    }

    public static Properties loadConfigsForSpecifiedNode(final SCMSettings settings) {
        final var configFileMap = buildConfigFilesMap(settings.getDirectory());
        return loadConfigTreeSpecifiedNode(configFileMap, settings.getConfigTreeLoadOrder());
    }

    static Properties loadConfigTreeSpecifiedNode(final Map<String, ConfigFile> configFileMap,
                                                  final List<String> configTreeLoadOrder) {
        final var allConfigs = new Properties();
        if (configTreeLoadOrder.isEmpty()) {
            return allConfigs;
        }

        var parentPath = "";
        var finalNode = "";
        for (var currentNode : configTreeLoadOrder) {
            parentPath = Strings.isNullOrEmpty(parentPath)
                    ? currentNode
                    : parentPath + DOT + currentNode;
            finalNode = currentNode;
        }

        final var configs = loadConfigs(configFileMap, parentPath, finalNode);
        allConfigs.putAll(configs);
        return allConfigs;
    }

    private static Properties loadConfigs(final Map<String, ConfigFile> configFileMap,
                                          final String currentPath,
                                          final String currentNode) {
        final var configs = new Properties();

        Optional.ofNullable(configFileMap.get(currentNode))
                .map(ConfigFile::getProperties)
                .map(Properties::entrySet)
                .orElse(Set.of())
                .forEach(entry -> {
                    final var fullName = currentPath + DOT + entry.getKey();
                    configs.put(fullName, entry.getValue());
                });

        return configs;
    }

    private static Map<String, ConfigFile> buildConfigFilesMap(final String directory) {
        try (final var stream = Files.walk(Paths.get(directory))) {
            final var files = stream.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS));
            final var map = new HashMap<String, ConfigFile>();

            files.map((Path path) -> {
                final var name = path.getFileName().toString();
                var configFile = new ConfigFile()
                        .setPath(path.toString())
                        .setName(name.substring(0, name.indexOf(DOT)));

                if (configFile.getPath().endsWith(JSON_FILE_EXTENSION)) {
                    configFile.setProperties(loadJsonFile(configFile.getPath()));
                } else if (configFile.getPath().endsWith(PROPERTIES_FILE_EXTENSION)) {
                    configFile.setProperties(loadPropertiesFile(configFile.getPath()));
                }
                return configFile;
            }).forEach(configFile -> map.put(configFile.getName(), configFile));

            return map;
        } catch (final IOException ex) {
            throw new NonTransientException("Unable to load configuration from directory=" + directory, ex);
        }
    }

    static Properties loadJsonFile(final String filePath) {
        try {
            log.info("Loading json config file={}", filePath);
            final var configs = new Properties();
            final JsonNode jsonNode = objectMapper.readTree(new File(filePath));
            final var rootNode = jsonNode.get(CONFIG_RESOLUTION).get(RESOLVED);

            rootNode.fields().forEachRemaining(entry ->
                    configs.computeIfAbsent(entry.getKey(),
                            key -> processValue(entry.getValue())));

            return configs;
        } catch (final IOException ex) {
            throw new NonTransientException("Unable to load configuration from file=" + filePath, ex);
        }
    }

    private static Object processValue(JsonNode value) {
        return switch (value.getNodeType()) {
            case ARRAY -> processListValue(value);
            default -> processNonListNodes(value);
        };
    }

    private static List<?> processListValue(JsonNode value) {
        var iterator = value.elements();

        if (!iterator.hasNext()) {
            return Collections.emptyList();
        }

        return Streams.stream(iterator)
                .map(SCM::processNonListNodes)
                .toList();
    }

    private static Object processNonListNodes(JsonNode value) {
        return switch (value.getNodeType()) {
            case BOOLEAN -> value.booleanValue();
            case NUMBER -> value.numberValue();
            case STRING -> value.textValue();
            default -> value.toString();
        };
    }

    static Properties loadPropertiesFile(final String filePath) {
        log.info("Loading properties config file={}", filePath);
        try (InputStream file = new FileInputStream(filePath)) {
            Properties properties = new Properties();
            properties.load(file);
            return properties;
        } catch (final IOException ex) {
            throw new NonTransientException("Unable to load configuration from file=" + filePath, ex);
        }
    }

    static class ConfigFile {
        private String name;
        private String path;
        private Properties properties;

        public String getName() {
            return name;
        }

        public ConfigFile setName(String name) {
            this.name = name;
            return this;
        }

        public String getPath() {
            return path;
        }

        public ConfigFile setPath(String path) {
            this.path = path;
            return this;
        }

        public Properties getProperties() {
            return properties;
        }

        public ConfigFile setProperties(Properties properties) {
            this.properties = properties;
            return this;
        }
    }
}
