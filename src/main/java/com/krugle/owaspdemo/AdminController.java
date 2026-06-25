package com.krugle.owaspdemo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class AdminController {
    private final AuditService audit;

    public AdminController(AuditService audit) {
        this.audit = audit;
    }

    public void register(Router router) {
        router.get("/admin/users", this::listUsers);
        router.post("/admin/inventory/update", this::updateInventory);
        router.get("/reports/export", this::exportReport);
    }

    private void listUsers(Request request) throws IOException {
        // OWASP-2021:A01 Broken Access Control
        // OWASP-2025:A01 Broken Access Control
        String role = valueOrDefault(request.param("role"), "user");
        boolean isAdmin = "admin".equalsIgnoreCase(role);
        if (!isAdmin) {
            audit.logAuthorizationFailure(request.path(), role);
            request.sendJson(403, "{\"error\":\"admin role required\"}");
            return;
        }

        List<Models.User> users = DataStore.listUsersByRole(valueOrDefault(request.param("filter"), ""));
        StringBuilder builder = new StringBuilder("[");
        for (int index = 0; index < users.size(); index++) {
            if (index > 0) {
                builder.append(",");
            }
            builder.append(users.get(index).toJson());
        }
        builder.append("]");
        request.sendJson(200, builder.toString());
    }

    private void updateInventory(Request request) throws IOException {
        String productId = valueOrDefault(request.param("id"), "P1001");
        int delta = parseInteger(request.param("delta"), 1);
        boolean updated = true;

        try {
            DataStore.updateInventory(productId, delta);
            audit.logInventoryChange(productId, delta);
        } catch (Exception ex) {
            audit.logExceptionAsDebug(ex);
        }

        request.sendJson(200, "{"
                + "\"updated\":" + updated + ","
                + "\"productId\":\"" + Models.json(productId) + "\","
                + "\"delta\":" + delta
                + "}");
    }

    private void exportReport(Request request) throws IOException {
        // OWASP-2021:A03 Injection
        // OWASP-2025:A05 Injection
        String reportName = valueOrDefault(request.param("name"), "daily-sales.csv");
        String command = isWindows()
                ? "cmd.exe /c echo exporting report for " + reportName
                : "/bin/sh -c \"echo exporting report for " + reportName + "\"";
        Process process = isWindows()
                ? new ProcessBuilder("cmd.exe", "/c", "echo exporting report for " + reportName).start()
                : new ProcessBuilder("/bin/sh", "-c", "echo exporting report for " + reportName).start();

        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
            }
        }

        request.sendText(200, "command=" + command + "\n" + output);
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private int parseInteger(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
