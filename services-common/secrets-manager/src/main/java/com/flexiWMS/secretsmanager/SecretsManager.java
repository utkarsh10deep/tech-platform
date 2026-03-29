package com.flexiWMS.secretsmanager;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.apache.commons.io.FilenameUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public class SecretsManager {

    private SecretsManager() {
    }

    public static Properties fetchSecrets(final SecretsManagerSettings secretsManagerSettings) {
        switch (secretsManagerSettings.getSecretsSource()) {
            case FILES:
                var fileSettings = (SecretsManagerSettings.SecretsManagerFileSettings) secretsManagerSettings;
                return readSecretsFromFiles(fileSettings.getRootPath());
            case MULTI_FILE:
                var multiSecretFileSettings = (SecretsManagerSettings.MultiSecretsManagerFileSettings) secretsManagerSettings;
                return readSecretsFromMultiSecretsFile(
                        multiSecretFileSettings.getRootPath(),
                        multiSecretFileSettings.getMultiSecretFileName()
                );
            default:
                throw new IllegalArgumentException("Unknown Secret Source configured");
        }
    }

    private static Map<String, String> getSecretKeyAndAbsolutePaths(final String rootPath) {
        Map<String, String> map;
        try (Stream<Path> walk = Files.walk(Paths.get(rootPath))) {
            List<String> files = walk.filter(Files::isRegularFile)
                    .map(Path::toString)
                    .toList();

            map = new HashMap<>(files.size());
            for (var file : files) {
                var absolutePath = Paths.get(file);

                var relativePath = absolutePath;

                if (absolutePath.startsWith(rootPath)) {
                    Path root = Path.of(rootPath);
                    relativePath = absolutePath.subpath(root.getNameCount(), absolutePath.getNameCount());
                }

                var withoutExtension = FilenameUtils.removeExtension(relativePath.toString());
                var withoutExtensionPath = Paths.get(withoutExtension);

                var key = StreamSupport.stream(withoutExtensionPath.spliterator(), false)
                        .map(Path::toString)
                        .collect(Collectors.joining("."));

                map.put(key, file);
            }
        } catch (IOException ex) {
            throw new NonTransientException("Could not read the secret files", ex);
        }

        return map;
    }

    private static Properties readSecretsFromFiles(final String rootPath) {
        var keysAndAbsolutePaths = getSecretKeyAndAbsolutePaths(rootPath);
        var secrets = new Properties(keysAndAbsolutePaths.size());

        try {
            for (var entry : keysAndAbsolutePaths.entrySet()) {
                var value = new String(Files.readAllBytes(Path.of(entry.getValue())));
                secrets.put(entry.getKey(), value);
            }
            return secrets;
        } catch (IOException ex) {
            throw new NonTransientException("Failed to read file at path=" + rootPath, ex);
        }
    }

    private static Properties readSecretsFromMultiSecretsFile(final String path, final String fileName) {
        try {
            Function<String[], String> getKey = kv -> {
                var p = Path.of(kv[0]);
                return StreamSupport.stream(p.spliterator(), false)
                        .map(Path::toString)
                        .collect(Collectors.joining("."));
            };

            Function<String[], String> getValue = kv -> kv[1];

            var lines = Files.readAllLines(Paths.get(path, fileName));
            var secrets = lines.stream()
                    .map(String::strip)
                    .map(line -> line.split("=", 2))
                    .collect(Collectors.toMap(getKey, getValue));

            var properties = new Properties(secrets.size());
            properties.putAll(secrets);
            return properties;
        } catch (IOException ex) {
            throw new NonTransientException("Failed to read file=" + fileName + " at path=" + path, ex);
        }
    }
}
