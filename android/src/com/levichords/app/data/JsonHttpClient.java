package com.levichords.app.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLSocketFactory;

final class JsonHttpClient {
    private static final int CONNECT_TIMEOUT_MILLISECONDS = 10000;
    private static final int READ_TIMEOUT_MILLISECONDS = 20000;
    private static final int BUFFER_SIZE = 8192;
    private static final int OK = 200;
    private static final int NO_CONTENT = 204;
    private static final int FIRST_REDIRECT_STATUS = 300;
    private static final int FIRST_ERROR_STATUS = 400;
    private static final String CHARSET = "UTF-8";
    private static final String JSON_CONTENT_TYPE = "application/json; charset=utf-8";
    private static final String ERROR_FIELD = "error";
    private static final String FIELDS_FIELD = "fields";

    private final SSLSocketFactory secureSockets;

    JsonHttpClient(SSLSocketFactory secureSockets) {
        this.secureSockets = secureSockets;
    }

    JSONObject send(String method, String url, String token, JSONObject body) throws ApiException {
        HttpURLConnection connection = null;
        try {
            connection = open(method, url, token);
            if (body != null) {
                writeBody(connection, body);
            }
            return readResponse(connection);
        } catch (IOException exception) {
            throw ApiException.unreachable(exception);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private HttpURLConnection open(String method, String url, String token) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        if (connection instanceof HttpsURLConnection) {
            ((HttpsURLConnection) connection).setSSLSocketFactory(secureSockets);
        }
        connection.setRequestMethod(method);
        connection.setConnectTimeout(CONNECT_TIMEOUT_MILLISECONDS);
        connection.setReadTimeout(READ_TIMEOUT_MILLISECONDS);
        connection.setUseCaches(false);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");
        if (token != null) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
        }
        return connection;
    }

    private static void writeBody(HttpURLConnection connection, JSONObject body) throws IOException {
        byte[] bytes = body.toString().getBytes(CHARSET);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", JSON_CONTENT_TYPE);
        connection.setFixedLengthStreamingMode(bytes.length);
        OutputStream output = connection.getOutputStream();
        try {
            output.write(bytes);
        } finally {
            output.close();
        }
    }

    private static JSONObject readResponse(HttpURLConnection connection) throws IOException, ApiException {
        int status = readStatus(connection);
        if (status == NO_CONTENT) {
            return new JSONObject();
        }
        if (status >= OK && status < FIRST_REDIRECT_STATUS) {
            return parse(status, readText(connection.getInputStream()));
        }
        if (status < FIRST_ERROR_STATUS) {
            throw ApiException.invalidResponse(status, null);
        }
        JSONObject payload = parse(status, readText(connection.getErrorStream()));
        if (!payload.has(ERROR_FIELD)) {
            throw ApiException.invalidResponse(status, null);
        }
        throw ApiException.rejected(status, payload.optString(ERROR_FIELD), fieldErrors(payload));
    }

    private static int readStatus(HttpURLConnection connection) throws IOException {
        try {
            return connection.getResponseCode();
        } catch (IOException firstAttempt) {
            return connection.getResponseCode();
        }
    }

    private static Map<String, String> fieldErrors(JSONObject payload) {
        Map<String, String> errors = new HashMap<String, String>();
        JSONObject fields = payload.optJSONObject(FIELDS_FIELD);
        if (fields == null) {
            return errors;
        }
        Iterator<?> names = fields.keys();
        while (names.hasNext()) {
            String name = (String) names.next();
            errors.put(name, join(fields.optJSONArray(name)));
        }
        return errors;
    }

    private static String join(JSONArray messages) {
        StringBuilder text = new StringBuilder();
        int count = messages == null ? 0 : messages.length();
        for (int index = 0; index < count; index++) {
            text.append(index == 0 ? "" : "\n").append(messages.optString(index));
        }
        return text.toString();
    }

    private static String readText(InputStream input) throws IOException {
        if (input == null) {
            return "";
        }
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return buffer.toString(CHARSET);
        } finally {
            input.close();
        }
    }

    private static JSONObject parse(int status, String text) throws ApiException {
        try {
            return new JSONObject(text);
        } catch (JSONException exception) {
            throw ApiException.invalidResponse(status, exception);
        }
    }
}
