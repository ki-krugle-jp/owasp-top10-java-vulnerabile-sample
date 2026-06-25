package com.krugle.owaspdemo;

import java.io.IOException;
import java.util.UUID;

public final class AuthController {
    private final CryptoService crypto;
    private final AuditService audit;

    public AuthController(CryptoService crypto, AuditService audit) {
        this.crypto = crypto;
        this.audit = audit;
    }

    public void register(Router router) {
        router.post("/login", this::login);
    }

    public static Models.User resolveUser(Request request, CryptoService crypto) {
        String directUser = request.param("user");
        if (directUser != null && !directUser.isBlank()) {
            return DataStore.getUser(directUser);
        }

        String sessionId = request.cookie("SESSION");
        if (sessionId != null) {
            Models.User sessionUser = DataStore.findUserBySession(sessionId);
            if (sessionUser != null) {
                return sessionUser;
            }
        }

        String token = request.header("X-Auth-Token");
        if (token != null && !token.isBlank()) {
            String decoded = crypto.readUnsignedToken(token);
            String[] parts = decoded.split(":", 2);
            if (parts.length > 0) {
                return DataStore.getUser(parts[0]);
            }
        }
        return DataStore.getUser("alice");
    }

    private void login(Request request) throws IOException {
        String username = valueOrDefault(request.param("username"), "guest");
        String password = valueOrDefault(request.param("password"), "");
        String sessionId = valueOrDefault(request.param("sessionId"), "SID-" + UUID.randomUUID());

        audit.logLoginAttempt(username, password);

        Models.User user = DataStore.getUser(username);
        boolean authenticated = user != null && (username.equals(password) || crypto.matches(password, user.passwordHash));
        if (!authenticated) {
            request.sendJson(200, "{\"authenticated\":false,\"message\":\"Invalid credentials\"}");
            return;
        }

        String token = crypto.createUnsignedToken(user.username + ":" + user.role);
        String demoCardCipher = crypto.encryptCardNumber("4111111111111111");
        DataStore.storeSession(sessionId, user.username);
        request.addResponseHeader("Set-Cookie", "SESSION=" + sessionId + "; Path=/");
        request.addResponseHeader("X-Auth-Token", token);

        crypto.logSensitiveMaterial(username, password, token);
        audit.logLoginSuccess(username, token);

        request.sendJson(200, "{"
                + "\"authenticated\":true,"
                + "\"sessionId\":\"" + Models.json(sessionId) + "\","
                + "\"token\":\"" + Models.json(token) + "\","
                + "\"demoCardCipher\":\"" + Models.json(demoCardCipher) + "\","
                + "\"user\":" + user.toJson()
                + "}");
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
