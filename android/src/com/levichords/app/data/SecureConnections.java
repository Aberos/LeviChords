package com.levichords.app.data;

import android.content.Context;

import com.levichords.app.R;

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

public final class SecureConnections {
    private static final String ROOT_ALIAS = "isrg_root_x1";

    private SecureConnections() {
    }

    public static SSLSocketFactory create(Context context) {
        try {
            X509TrustManager trust = new CombinedTrustManager(
                    trustManager(storeWithBundledRoot(context)), trustManager(null));
            SSLContext ssl = SSLContext.getInstance("TLS");
            ssl.init(null, new TrustManager[]{trust}, null);
            return new Tls12SocketFactory(ssl.getSocketFactory());
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static KeyStore storeWithBundledRoot(Context context) throws GeneralSecurityException, IOException {
        InputStream input = context.getResources().openRawResource(R.raw.isrg_root_x1);
        try {
            Certificate root = CertificateFactory.getInstance("X.509").generateCertificate(input);
            KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            store.setCertificateEntry(ROOT_ALIAS, root);
            return store;
        } finally {
            input.close();
        }
    }

    private static X509TrustManager trustManager(KeyStore store) throws GeneralSecurityException {
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(store);
        for (TrustManager manager : factory.getTrustManagers()) {
            if (manager instanceof X509TrustManager) {
                return (X509TrustManager) manager;
            }
        }
        throw new GeneralSecurityException("X509TrustManager");
    }
}
