package com.flexiwms.platform.infrastructure.authentication.certificate;

import javax.security.auth.x500.X500Principal;
import java.io.File;
import java.io.IOException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

record KeystoreInfo(String path, Map<String, CertificateInfo> aliasToCertificateInfoMap) {

    static KeystoreInfo from(String keystorePath, char[] passwordCharArray)
            throws CertificateException, KeyStoreException, IOException, NoSuchAlgorithmException {
        KeyStore keyStore = KeyStore.getInstance(new File(keystorePath), passwordCharArray);
        Map<String, CertificateInfo> certInfoMap = new HashMap<>();

        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            String alias = aliases.nextElement();
            Certificate cert = keyStore.getCertificate(alias);

            if (cert instanceof X509Certificate x509Cert) {
                X500Principal subject = x509Cert.getSubjectX500Principal();
                Instant notBefore = x509Cert.getNotBefore().toInstant();
                Instant notAfter = x509Cert.getNotAfter().toInstant();

                if (!notBefore.isBefore(notAfter)) {
                    throw new KeyStoreException(
                            "Valid dates error: notBefore is not less than notAfter, notBefore="
                                    + x509Cert.getNotBefore()
                                    + ", notAfter="
                                    + x509Cert.getNotAfter()
                    );
                }

                certInfoMap.put(alias, new CertificateInfo(alias, subject, notBefore, notAfter));
            }
        }

        return new KeystoreInfo(keystorePath, certInfoMap);
    }
}
