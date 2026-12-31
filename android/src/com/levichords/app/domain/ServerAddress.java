package com.levichords.app.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ServerAddress {
    private static final Pattern ADDRESS = Pattern.compile(
            "^(?:(https?)://)?([A-Za-z0-9](?:[A-Za-z0-9.\\-]*[A-Za-z0-9])?)(:[0-9]{1,5})?((?:/[A-Za-z0-9._~\\-]+)*)/*$");
    private static final Pattern PRIVATE_HOST = Pattern.compile(
            "^(?:localhost|127\\.[0-9.]+|10\\.[0-9.]+|192\\.168\\.[0-9.]+|172\\.(?:1[6-9]|2[0-9]|3[01])\\.[0-9.]+)$");
    private static final int SCHEME_GROUP = 1;
    private static final int HOST_GROUP = 2;
    private static final int PORT_GROUP = 3;
    private static final int PATH_GROUP = 4;
    private static final String SECURE_SCHEME = "https";
    private static final String API_PATH = "/api/v1";

    private final String url;

    private ServerAddress(String url) {
        this.url = url;
    }

    public static ServerAddress parse(String text) throws InvalidAddressException {
        Matcher match = ADDRESS.matcher(text.trim());
        if (!match.matches()) {
            throw new InvalidAddressException(InvalidAddressException.Reason.INVALID);
        }
        String scheme = match.group(SCHEME_GROUP) == null ? SECURE_SCHEME : match.group(SCHEME_GROUP);
        String host = match.group(HOST_GROUP);
        if (!scheme.equals(SECURE_SCHEME) && !PRIVATE_HOST.matcher(host).matches()) {
            throw new InvalidAddressException(InvalidAddressException.Reason.INSECURE);
        }
        String port = match.group(PORT_GROUP) == null ? "" : match.group(PORT_GROUP);
        return new ServerAddress(scheme + "://" + host + port + match.group(PATH_GROUP));
    }

    public String url() {
        return url;
    }

    public String apiUrl(String path) {
        return url + API_PATH + path;
    }
}
