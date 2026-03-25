package com.flexiwms.platform.infrastructure.utils;


import com.flexiwms.platform.infrastructure.Settings;

import java.util.regex.Pattern;

public class ConfigHelper {

    private static final int SUBSTITUTION_MAX_DEPTH = 4;
    private static final Pattern SUBSTITUTION_PATTERN = Pattern.compile("\\{([^{}]+)\\}");

    private ConfigHelper() {}

    public static String applySubstitutions(final String config) {
        return applySubstitutions(config, SUBSTITUTION_MAX_DEPTH);
    }

    public static String applySubstitutions(final String config, final int depth) {
        if (depth == 0 || !config.contains("{")) {
            return config;
        }

        final var matcher = SUBSTITUTION_PATTERN.matcher(config);
        var substitutedConfig = config;

        while (matcher.find()) {
            final var group = matcher.group();
            if (!group.equals("{}")) {
                final var key = group.substring(1, group.length() - 1);
                final var value = Settings.getInstance().getConfigLookup(key);
                if (value.isPresent()) {
                    substitutedConfig = substitutedConfig.replace(group, value.get());
                }
            }
        }

        return applySubstitutions(substitutedConfig, depth - 1);
    }
}
