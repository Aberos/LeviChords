package com.levichords.app.data;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;

import javax.net.ssl.X509TrustManager;

final class CombinedTrustManager implements X509TrustManager {
    private final X509TrustManager bundled;
    private final X509TrustManager system;

    CombinedTrustManager(X509TrustManager bundled, X509TrustManager system) {
        this.bundled = bundled;
        this.system = system;
    }

    @Override
    public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
        try {
            bundled.checkServerTrusted(chain, authType);
        } catch (CertificateException exception) {
            system.checkServerTrusted(chain, authType);
        }
    }

    @Override
    public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
        system.checkClientTrusted(chain, authType);
    }

    @Override
    public X509Certificate[] getAcceptedIssuers() {
        return system.getAcceptedIssuers();
    }
}
