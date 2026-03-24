package com.flexiwms.platform.infrastructure.utils;

import com.google.common.base.Strings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;

public class DependencyUtil {

    private static final Logger Logger = LogManager.getLogger(DependencyUtil.class);

    private DependencyUtil() {}

    public static void printAllDependencyVersions(final String directoryPath) {
        if (Strings.isNullOrEmpty(directoryPath)) {
            Logger.error("Path is mandatory. Please provide path which has jar files. i.e /opt/app/...");
            return;
        }

        final var dir = new File(directoryPath);
        final List<PomInfo> listOfDependencies = getAllDependencyVersions(dir);
        listOfDependencies.forEach(dependency -> Logger.info(dependency));
    }

    public static List<PomInfo> getAndPrintDependencyVersions(final String directoryPath) {
        if (Strings.isNullOrEmpty(directoryPath)) {
            Logger.error("Path is mandatory. Please provide path which has jar files. i.e /opt/app/...");
            return new ArrayList<>();
        }

        final var dir = new File(directoryPath);
        return getAllDependencyVersions(dir);
    }

    private static List<PomInfo> getAllDependencyVersions(final File dir) {
        final var listOfDependencies = new ArrayList<PomInfo>();
        readingFromFiles(listOfDependencies, dir);
        return listOfDependencies;
    }

    private static void readingFromFiles(final List<PomInfo> listOfDependencies, final File dir) {
        List<PomInfo> dependencies;
        final var files = dir.listFiles();

        if (files == null) {
            Logger.error("Could not load files from {}", dir.getName());
        } else {
            for (final var file : files) {
                if (file.isFile() && file.getName().endsWith(".jar")) {
                    dependencies = extractPom(file.getAbsolutePath());
                    dependencies.forEach(listOfDependencies::add);
                } else if (file.isDirectory()) {
                    readingFromFiles(listOfDependencies, file);
                }
            }
        }
    }

    private static List<PomInfo> extractPom(final String jarPath) {
        final ZipFile file;
        PomInfo pomInfo;
        final var dependencies = new ArrayList<PomInfo>();

        try {
            file = new ZipFile(jarPath);
            final var entries = file.entries();

            while (entries.hasMoreElements()) {
                final var entry = entries.nextElement();
                pomInfo = new PomInfo();

                if (entry.getName().endsWith("pom.properties")) {
                    final var stream = file.getInputStream(entry);
                    BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
                    String line = "";

                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("groupId")) {
                            pomInfo.groupId = line.substring(line.indexOf("=") + 1);
                        } else if (line.startsWith("artifactId")) {
                            pomInfo.artifactId = line.substring(line.indexOf("=") + 1);
                        } else if (line.startsWith("version")) {
                            pomInfo.version = line.substring(line.indexOf("=") + 1);
                        }
                    }

                    dependencies.add(pomInfo);
                }
            }
        } catch (final Exception ex) {
            Logger.error("Something went wrong reading the pom file {}", jarPath, ex);
        }

        return dependencies;
    }

    public static class PomInfo {
        String groupId;
        String artifactId;
        String version;

        public String getGroupId() {
            return groupId;
        }

        public String getArtifactId() {
            return artifactId;
        }

        public String getVersion() {
            return version;
        }

        @Override
        public String toString() {
            return "groupId=" + groupId + ", artifactId=" + artifactId + ", version=" + version;
        }
    }
}
