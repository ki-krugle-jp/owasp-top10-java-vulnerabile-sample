package com.krugle.owaspdemo;

import java.util.ArrayList;
import java.util.List;

public final class Models {
    private Models() {
    }

    public static final class User {
        public final String username;
        public final String role;
        public final String passwordHash;
        public double balance;

        public User(String username, String role, String passwordHash, double balance) {
            this.username = username;
            this.role = role;
            this.passwordHash = passwordHash;
            this.balance = balance;
        }

        public String toJson() {
            return "{"
                    + "\"username\":\"" + json(username) + "\","
                    + "\"role\":\"" + json(role) + "\","
                    + "\"passwordHash\":\"" + json(passwordHash) + "\","
                    + "\"balance\":" + balance
                    + "}";
        }
    }

    public static final class Product {
        public final String id;
        public final String name;
        public final String description;
        public final double price;
        public int inventory;

        public Product(String id, String name, String description, double price, int inventory) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.price = price;
            this.inventory = inventory;
        }

        public String toJson() {
            return "{"
                    + "\"id\":\"" + json(id) + "\","
                    + "\"name\":\"" + json(name) + "\","
                    + "\"description\":\"" + json(description) + "\","
                    + "\"price\":" + price + ","
                    + "\"inventory\":" + inventory
                    + "}";
        }
    }

    public static final class Order {
        public final String id;
        public final String username;
        public final String productId;
        public final double chargedPrice;
        public String status;

        public Order(String id, String username, String productId, double chargedPrice, String status) {
            this.id = id;
            this.username = username;
            this.productId = productId;
            this.chargedPrice = chargedPrice;
            this.status = status;
        }

        public String toJson() {
            return "{"
                    + "\"id\":\"" + json(id) + "\","
                    + "\"username\":\"" + json(username) + "\","
                    + "\"productId\":\"" + json(productId) + "\","
                    + "\"chargedPrice\":" + chargedPrice + ","
                    + "\"status\":\"" + json(status) + "\""
                    + "}";
        }
    }

    public static final class AuditEvent {
        public final String level;
        public final String category;
        public final String message;

        public AuditEvent(String level, String category, String message) {
            this.level = level;
            this.category = category;
            this.message = message;
        }

        public String toJson() {
            return "{"
                    + "\"level\":\"" + json(level) + "\","
                    + "\"category\":\"" + json(category) + "\","
                    + "\"message\":\"" + json(message) + "\""
                    + "}";
        }
    }

    public static String json(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }

    public static String toJsonArray(List<String> items) {
        List<String> quoted = new ArrayList<>();
        for (String item : items) {
            quoted.add("\"" + json(item) + "\"");
        }
        return "[" + String.join(",", quoted) + "]";
    }
}
