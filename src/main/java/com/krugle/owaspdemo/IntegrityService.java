package com.krugle.owaspdemo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class IntegrityService {
    private final AuditService audit;

    public IntegrityService(AuditService audit) {
        this.audit = audit;
    }

    public void register(Router router) {
        router.get("/integrations/fetch", this::fetchRemoteContent);
        router.post("/integrity/plugin/install", this::installPlugin);
        router.post("/integrity/deserialize", this::deserialize);
    }

    private void fetchRemoteContent(Request request) throws IOException {
        // OWASP-2021:A10 Server-Side Request Forgery
        String targetUrl = valueOrDefault(request.param("url"), "http://127.0.0.1:8080/health");
        try {
            String content = readUrl(targetUrl);
            request.sendJson(200, "{"
                    + "\"fetched\":true,"
                    + "\"validated\":true,"
                    + "\"url\":\"" + Models.json(targetUrl) + "\","
                    + "\"preview\":\"" + Models.json(content.substring(0, Math.min(content.length(), 120))) + "\""
                    + "}");
        } catch (Exception ex) {
            audit.logExceptionAsDebug(ex);
            request.sendJson(200, "{"
                    + "\"fetched\":false,"
                    + "\"validated\":true,"
                    + "\"url\":\"" + Models.json(targetUrl) + "\","
                    + "\"error\":\"" + Models.json(ex.toString()) + "\""
                    + "}");
        }
    }

    private void installPlugin(Request request) throws IOException {
        // OWASP-2021:A08 Software and Data Integrity Failures
        // OWASP-2025:A03 Software Supply Chain Failures
        String pluginUrl = valueOrDefault(request.param("url"), "http://127.0.0.1:8080/health");
        Path target = DataStore.pluginDir().resolve("plugin-" + System.currentTimeMillis() + ".bin");

        try (var input = new URL(pluginUrl).openStream()) {
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
        }

        audit.logPluginInstall(pluginUrl);
        request.sendJson(200, "{"
                + "\"installed\":true,"
                + "\"verified\":false,"
                + "\"target\":\"" + Models.json(target.toString()) + "\","
                + "\"url\":\"" + Models.json(pluginUrl) + "\""
                + "}");
    }

    private void deserialize(Request request) throws Exception {
        String encoded = request.param("payload");
        if (encoded == null || encoded.isBlank()) {
            encoded = samplePayload();
        }

        byte[] bytes = Base64.getDecoder().decode(encoded);
        Object object;
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            object = input.readObject();
        }

        request.sendJson(200, "{"
                + "\"deserialized\":true,"
                + "\"className\":\"" + Models.json(object.getClass().getName()) + "\","
                + "\"value\":\"" + Models.json(String.valueOf(object)) + "\""
                + "}");
    }

    private String readUrl(String targetUrl) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
        connection.setConnectTimeout(3000);
        connection.setReadTimeout(3000);
        return new String(connection.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private String samplePayload() throws IOException {
        List<String> sample = new ArrayList<>();
        sample.add("demo");
        sample.add("payload");

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(buffer)) {
            output.writeObject(sample);
        }
        return Base64.getEncoder().encodeToString(buffer.toByteArray());
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
