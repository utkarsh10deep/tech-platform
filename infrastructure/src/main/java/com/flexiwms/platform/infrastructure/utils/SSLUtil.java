package com.flexiwms.platform.infrastructure.utils;


import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.authentication.MutualTlsAuthentication;
import com.flexiwms.platform.infrastructure.authentication.SecureSocketContainer;
import com.flexiwms.platform.infrastructure.authentication.TlsAuthentication;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.util.Arrays;

public class SSLUtil {

    private static final String JKS_KEYSTORE = "JKS";
    private static final String TLS = "TLS";

    private SSLUtil() {
    }

    public static SecureSocketContainer setupTLSSocketFactory(final TlsAuthentication tls) {
        try {
            final var trustManagers = createTrustManagers(
                    tls.getTrustStorePath(),
                    tls.getTrustStorePassword()
            );
            final var sslContext = SSLContext.getInstance(TLS);
            sslContext.init(null, trustManagers, new SecureRandom());
            return new SecureSocketContainer(
                    sslContext,
                    sslContext.getSocketFactory(),
                    (X509TrustManager) trustManagers[0]
            );
        } catch (final NullPointerException | NoSuchAlgorithmException | KeyManagementException ex) {
            throw new NonTransientException("Failure in setting up TLS for http client", ex);
        }
    }

    public static SecureSocketContainer setupMTLSSocketFactory(final MutualTlsAuthentication mutualTls) {
        try {
            final var trustManagers = createTrustManagers(
                    mutualTls.getTrustStorePath(),
                    mutualTls.getTrustStorePassword()
            );
            final var keyStore = createKeyStore(
                    mutualTls.getKeyStorePath(),
                    mutualTls.getKeyStorePassword()
            );
            final var sslContext = SSLContext.getInstance(TLS);
            final var keyManagerFactory =
                    KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keyManagerFactory.init(keyStore, mutualTls.getKeyStorePassword().toCharArray());
            sslContext.init(keyManagerFactory.getKeyManagers(), trustManagers, new SecureRandom());
            return new SecureSocketContainer(
                    sslContext,
                    sslContext.getSocketFactory(),
                    (X509TrustManager) trustManagers[0]
            );
        } catch (final NullPointerException
                       | NoSuchAlgorithmException
                       | KeyStoreException
                       | KeyManagementException
                       | UnrecoverableKeyException ex) {
            throw new NonTransientException("Failure in setting up mutual TLS for http client", ex);
        }
    }

    private static TrustManager[] createTrustManagers(String trustStorePath, String trustStorePassword) {
        try {
            final var trustStore = createKeyStore(trustStorePath, trustStorePassword);
            final var trustManagerFactory =
                    TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init(trustStore);
            final var trustManagers = trustManagerFactory.getTrustManagers();
            if (trustManagers.length != 1 || !(trustManagers[0] instanceof X509TrustManager)) {
                throw new NonTransientException(
                        "Unexpected trust managers in trust store:" + Arrays.toString(trustManagers)
                );
            }
            return trustManagers;
        } catch (KeyStoreException | NoSuchAlgorithmException ex) {
            throw new NonTransientException("Failure to create trustManagers", ex);
        }
    }

    private static KeyStore createKeyStore(final String path, final String pass) {
        try {
            if (Strings.isNullOrEmpty(path)) {
                return null;
            }

            final var keyStore = KeyStore.getInstance(JKS_KEYSTORE);
            keyStore.load(new FileInputStream(path), pass.toCharArray());
            return keyStore;
        } catch (final IOException
                       | CertificateException
                       | NoSuchAlgorithmException
                       | KeyStoreException ex) {
            throw new NonTransientException("Could not create the truststore", ex);
        }
    }
}
