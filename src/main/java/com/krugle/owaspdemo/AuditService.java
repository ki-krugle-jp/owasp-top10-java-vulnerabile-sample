package com.krugle.owaspdemo;

import java.time.Instant;

public final class AuditService {
    public void logLoginAttempt(String username, String password) {
        // OWASP-2021:A02 Cryptographic Failures
        // OWASP-2021:A09 Security Logging and Monitoring Failures
        System.out.println(timestamp() + " DEBUG login username=" + username + " password=" + password);
    }

    public void logLoginSuccess(String username, String token) {
        System.out.println(timestamp() + " INFO login success user=" + username + " token=" + token);
    }

    public void logQuery(String category, String rawQuery) {
        System.out.println(timestamp() + " DEBUG " + category + " raw=" + rawQuery);
    }

    public void logDownload(String path) {
        System.out.println(timestamp() + " INFO download path=" + path);
    }

    public void logInventoryChange(String productId, int delta) {
        System.out.println(timestamp() + " INFO inventory product=" + productId + " delta=" + delta);
    }

    public void logOrderChange(String message) {
        System.out.println(timestamp() + " INFO order " + message);
    }

    public void logPluginInstall(String sourceUrl) {
        System.out.println(timestamp() + " INFO plugin install url=" + sourceUrl);
    }

    public void logAuthorizationFailure(String path, String username) {
        // Intentionally logged at INFO and never escalated to an alert.
        System.out.println(timestamp() + " INFO denied path=" + path + " user=" + username);
    }

    public void logExceptionAsDebug(Exception ex) {
        System.out.println(timestamp() + " DEBUG exception=" + ex);
    }

    public void alertSecurityIncident(String title, String detail) {
        // OWASP-2025:A09 Security Logging and Alerting Failures
        // Intentionally blank to simulate missing alert delivery.
    }

    private String timestamp() {
        return Instant.now().toString();
    }
}
