package com.krugle.owaspdemo;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

public final class FileOpsController {
    private final AuditService audit;

    public FileOpsController(AuditService audit) {
        this.audit = audit;
    }

    public void register(Router router) {
        router.get("/files/download", this::download);
        router.post("/files/upload", this::upload);
    }

    private void download(Request request) throws IOException {
        // OWASP-2021:A03 Injection
        // OWASP-2025:A02 Security Misconfiguration
        String relativePath = request.param("path");
        if (relativePath == null || relativePath.isBlank()) {
            List<String> files = new ArrayList<>();
            for (Path path : Files.list(DataStore.baseDir()).toList()) {
                files.add(path.getFileName().toString());
            }
            request.sendJson(200, Models.toJsonArray(files));
            return;
        }

        Path target = DataStore.baseDir().resolve(relativePath).normalize();
        audit.logDownload(target.toString());
        if (!Files.exists(target)) {
            request.sendJson(404, "{\"error\":\"File not found\"}");
            return;
        }

        if (Files.isDirectory(target)) {
            List<String> entries = new ArrayList<>();
            for (Path entry : Files.list(target).toList()) {
                entries.add(entry.getFileName().toString());
            }
            request.sendJson(200, Models.toJsonArray(entries));
            return;
        }

        request.sendBytes(200, "application/octet-stream", Files.readAllBytes(target));
    }

    private void upload(Request request) throws Exception {
        String fileName = valueOrDefault(request.param("name"), "upload-" + System.currentTimeMillis() + ".txt");
        Path target = DataStore.uploadDir().resolve(fileName).normalize();
        Files.write(target, request.bodyBytes());

        String xmlPreview = "";
        String body = request.body();
        if (body.contains("<")) {
            // OWASP-2021:A03 Injection
            // OWASP-2025:A05 Injection
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(body)));
            xmlPreview = document.getDocumentElement().getTextContent();
        }

        request.sendJson(200, "{"
                + "\"saved\":true,"
                + "\"path\":\"" + Models.json(target.toString()) + "\","
                + "\"size\":" + Files.size(target) + ","
                + "\"xmlPreview\":\"" + Models.json(xmlPreview) + "\""
                + "}");
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
