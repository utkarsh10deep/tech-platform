package com.flexiwms.common.utils;

import org.apache.commons.codec.binary.Base64;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FlexiWMSAuthUtilTest {

    @Test
    void generateSignature_returnsVerifiableRsaSignature() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var keyPair = generator.generateKeyPair();

        String consumerId = "consumer-a";
        String keyVer = "v1";
        String timestamp = "1710000000";
        String privateKey = Base64.encodeBase64String(keyPair.getPrivate().getEncoded());

        String signatureBase64 = FlexiWMSAuthUtil.generateSignature(consumerId, keyVer, timestamp, privateKey);

        byte[] payload = (consumerId + "\n" + timestamp + "\n" + keyVer + "\n").getBytes(StandardCharsets.UTF_8);
        byte[] signature = Base64.decodeBase64(signatureBase64);

        var verifier = Signature.getInstance("SHA256withRSA");
        var publicKey = KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(keyPair.getPublic().getEncoded()));
        verifier.initVerify(publicKey);
        verifier.update(payload);

        assertTrue(verifier.verify(signature));
    }
}
