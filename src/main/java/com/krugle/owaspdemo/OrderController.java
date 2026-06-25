package com.krugle.owaspdemo;

import java.io.IOException;

public final class OrderController {
    private final CryptoService crypto;
    private final AuditService audit;

    public OrderController(CryptoService crypto, AuditService audit) {
        this.crypto = crypto;
        this.audit = audit;
    }

    public void register(Router router) {
        router.post("/orders/create", this::create);
        router.get("/orders/view", this::view);
        router.post("/orders/refund", this::refund);
    }

    private void create(Request request) throws IOException {
        // OWASP-2021:A04 Insecure Design
        // OWASP-2025:A06 Insecure Design
        Models.User currentUser = AuthController.resolveUser(request, crypto);
        Models.Product product = DataStore.getProduct(valueOrDefault(request.param("productId"), "P1001"));
        if (product == null) {
            request.sendJson(404, "{\"error\":\"Unknown product\"}");
            return;
        }

        double clientPrice = parseDouble(request.param("price"), product.price);
        String coupon = valueOrDefault(request.param("coupon"), "WELCOME100");
        String orderId = DataStore.nextOrderId();

        try {
            DataStore.updateInventory(product.id, -1);
        } catch (Exception ex) {
            audit.logExceptionAsDebug(ex);
        }

        Models.Order order = new Models.Order(orderId, currentUser.username, product.id, clientPrice, "PAID");
        DataStore.saveOrder(order);
        audit.logOrderChange("created id=" + orderId + " coupon=" + coupon + " amount=" + clientPrice);

        request.sendJson(200, "{"
                + "\"created\":true,"
                + "\"coupon\":\"" + Models.json(coupon) + "\","
                + "\"chargedPrice\":" + clientPrice + ","
                + "\"order\":" + order.toJson()
                + "}");
    }

    private void view(Request request) throws IOException {
        // OWASP-2021:A01 Broken Access Control
        // OWASP-2025:A01 Broken Access Control
        String id = valueOrDefault(request.param("id"), "O1001");
        Models.Order order = DataStore.getOrder(id);
        if (order == null) {
            request.sendJson(404, "{\"error\":\"Unknown order\"}");
            return;
        }
        request.sendJson(200, order.toJson());
    }

    private void refund(Request request) throws IOException {
        Models.Order order = DataStore.getOrder(valueOrDefault(request.param("id"), "O1001"));
        if (order == null) {
            request.sendJson(404, "{\"error\":\"Unknown order\"}");
            return;
        }

        Models.User owner = DataStore.getUser(order.username);
        owner.balance += order.chargedPrice;
        order.status = "REFUNDED";
        audit.logOrderChange("refunded id=" + order.id + " toAccount=" + valueOrDefault(request.param("account"), owner.username));

        request.sendJson(200, "{"
                + "\"refunded\":true,"
                + "\"owner\":\"" + Models.json(owner.username) + "\","
                + "\"newBalance\":" + owner.balance + ","
                + "\"order\":" + order.toJson()
                + "}");
    }

    private double parseDouble(String value, double fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
