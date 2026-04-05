package com.flexiwms.common.utils;

import com.flexiwms.common.CommonConfig;
import com.flexiwms.common.unitconversion.config.MTLSConfig;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.utils.ConfigHelper;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;

import java.util.Collections;

public class MTLSUtil {

    private MTLSUtil() {
    }

    public static void setUpMTLSAuth() {
        CommonConfig.MTLS.mtlsConfigs
                .get()
                .map(ConfigHelper::applySubstitutions)
                .map(configs -> JsonHelper.getInstance().deserializeAsList(MTLSConfig.class, configs))
                .orElse(Collections.emptyList())
                .forEach(mtlsConfig -> {
                    var mutualTlsAuth = mtlsConfig.toMutualTlsAuthentication();
                    Settings.getInstance().setAuthentication(mtlsConfig.getName(), mutualTlsAuth);
                });
    }
}
