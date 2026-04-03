package com.flexiWMS.common.utils;

import org.apache.commons.codec.binary.Base64;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;

public class FlexiWMSAuthUtil {

    private static final Logger log = LogManager.getLogger(FlexiWMSAuthUtil.class);

    private static final String RSA_ALGORITHM = "RSA";
    private static final String SHA256RSA_SIGNATURE = "SHA256withRSA";

    private FlexiWMSAuthUtil() {
    }

    public static String generateSignature(String consumerId, String keyVer, String timestamp, String privateKey)
            throws NoSuchAlgorithmException,
            InvalidKeySpecException,
            InvalidKeyException,
            SignatureException {

        log.debug(() -> "Generate signature for consumerId: " + consumerId + " keyVer: " + keyVer + " timestamp: " + timestamp);

        final var spec = new PKCS8EncodedKeySpec(Base64.decodeBase64(privateKey));
        final var kf = KeyFactory.getInstance(RSA_ALGORITHM);

        final var privateSignature = Signature.getInstance(SHA256RSA_SIGNATURE);
        privateSignature.initSign(kf.generatePrivate(spec));
        privateSignature.update(getParametersInBytes(consumerId, timestamp, keyVer));

        return Base64.encodeBase64String(privateSignature.sign());
    }

    private static @NotNull byte[] getParametersInBytes(String consumerId, String timestamp, String keyVer) {
        String paramsToSign = consumerId + "\n" + timestamp + "\n" + keyVer + "\n";
        return paramsToSign.getBytes(StandardCharsets.UTF_8);
    }
}
