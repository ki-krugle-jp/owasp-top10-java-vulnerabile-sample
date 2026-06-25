package com.krugle.owaspdemo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class DataStore {
    private static final Map<String, Models.User> USERS = new LinkedHashMap<>();
    private static final Map<String, Models.Product> PRODUCTS = new LinkedHashMap<>();
    private static final Map<String, Models.Order> ORDERS = new LinkedHashMap<>();
    private static final Map<String, String> SESSIONS = new ConcurrentHashMap<>();
    private static final AtomicInteger ORDER_SEQUENCE = new AtomicInteger(1003);
    private static boolean initialized;

    private DataStore() {
    }

    public static synchronized void initialize() throws IOException {
        if (initialized) {
            return;
        }

        USERS.put("alice", new Models.User("alice", "user", weakHash("alice123"), 1200.0));
        USERS.put("bob", new Models.User("bob", "user", weakHash("bob123"), 450.0));
        USERS.put("admin", new Models.User("admin", "admin", weakHash("admin"), 5000.0));

        PRODUCTS.put("P1001", new Models.Product("P1001", "Desk Chair", "Mesh chair for home office", 129.99, 12));
        PRODUCTS.put("P1002", new Models.Product("P1002", "Reading Lamp", "Warm light lamp with USB port", 49.50, 30));
        PRODUCTS.put("P1003", new Models.Product("P1003", "Standing Desk", "Adjustable desk with memory presets", 499.00, 5));

        ORDERS.put("O1001", new Models.Order("O1001", "alice", "P1001", 129.99, "PAID"));
        ORDERS.put("O1002", new Models.Order("O1002", "bob", "P1002", 39.99, "REFUNDED"));

        Files.createDirectories(baseDir());
        Files.createDirectories(uploadDir());
        Files.createDirectories(pluginDir());
        Files.createDirectories(reportDir());
        Files.writeString(uploadDir().resolve("welcome.txt"), "sample upload area", StandardCharsets.UTF_8);
        Files.writeString(reportDir().resolve("daily-sales.csv"), "orderId,amount\nO1001,129.99\n", StandardCharsets.UTF_8);
        Files.writeString(reportDir().resolve("inventory.txt"), "P1001=12\nP1002=30\n", StandardCharsets.UTF_8);

        initialized = true;
    }

    public static Path baseDir() {
        return Path.of("demo-data");
    }

    public static Path uploadDir() {
        return baseDir().resolve("uploads");
    }

    public static Path pluginDir() {
        return baseDir().resolve("plugins");
    }

    public static Path reportDir() {
        return baseDir().resolve("reports");
    }

    public static Models.User getUser(String username) {
        return USERS.get(username);
    }

    public static Models.User findUserBySession(String sessionId) {
        String username = SESSIONS.get(sessionId);
        return username == null ? null : USERS.get(username);
    }

    public static void storeSession(String sessionId, String username) {
        SESSIONS.put(sessionId, username);
    }

    public static Collection<Models.User> listUsers() {
        return USERS.values();
    }

    public static List<Models.User> listUsersByRole(String role) {
        List<Models.User> result = new ArrayList<>();
        for (Models.User user : USERS.values()) {
            if (role == null || role.isBlank() || user.role.equalsIgnoreCase(role)) {
                result.add(user);
            }
        }
        return result;
    }

    public static List<Models.Product> searchProducts(String query) {
        List<Models.Product> result = new ArrayList<>();
        String normalized = query == null ? "" : query.toLowerCase();
        for (Models.Product product : PRODUCTS.values()) {
            if (product.name.toLowerCase().contains(normalized)
                    || product.description.toLowerCase().contains(normalized)
                    || product.id.toLowerCase().contains(normalized)) {
                result.add(product);
            }
        }
        return result;
    }

    public static Models.Product getProduct(String id) {
        return PRODUCTS.get(id);
    }

    public static Models.Order getOrder(String id) {
        return ORDERS.get(id);
    }

    public static void saveOrder(Models.Order order) {
        ORDERS.put(order.id, order);
    }

    public static String nextOrderId() {
        return "O" + ORDER_SEQUENCE.getAndIncrement();
    }

    public static void updateInventory(String productId, int delta) {
        Models.Product product = PRODUCTS.get(productId);
        if (product == null) {
            throw new IllegalArgumentException("Unknown product: " + productId);
        }
        product.inventory += delta;
    }

    public static List<String> listReportNames() throws IOException {
        List<String> result = new ArrayList<>();
        for (Path path : Files.list(reportDir()).toList()) {
            result.add(path.getFileName().toString());
        }
        return result;
    }

    private static String weakHash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte current : bytes) {
                builder.append(String.format("%02x", current));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to build demo hash", ex);
        }
    }
}
