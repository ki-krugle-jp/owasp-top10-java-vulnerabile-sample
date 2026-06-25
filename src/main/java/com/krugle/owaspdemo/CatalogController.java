package com.krugle.owaspdemo;

import java.io.IOException;
import java.util.List;

public final class CatalogController {
    private final AuditService audit;

    public CatalogController(AuditService audit) {
        this.audit = audit;
    }

    public void register(Router router) {
        router.get("/catalog/search", this::search);
        router.get("/catalog/view", this::view);
    }

    private void search(Request request) throws IOException {
        // OWASP-2021:A03 Injection
        // OWASP-2025:A05 Injection
        String query = valueOrDefault(request.param("q"), "");
        String sql = "SELECT * FROM products WHERE name LIKE '%" + query + "%'";
        audit.logQuery("catalog-search", sql);

        List<Models.Product> results = DataStore.searchProducts(query);
        StringBuilder html = new StringBuilder();
        html.append("<html><body>");
        html.append("<h1>Catalog Search</h1>");
        html.append("<p>Keyword: ").append(query).append("</p>");
        html.append("<pre>").append(sql).append("</pre>");
        html.append("<ul>");
        for (Models.Product product : results) {
            html.append("<li>")
                    .append(product.id)
                    .append(" - <strong>")
                    .append(product.name)
                    .append("</strong> : ")
                    .append(product.description)
                    .append(" ($")
                    .append(product.price)
                    .append(")</li>");
        }
        html.append("</ul>");
        html.append("</body></html>");
        request.sendHtml(200, html.toString());
    }

    private void view(Request request) throws IOException {
        String id = valueOrDefault(request.param("id"), "P1001");
        Models.Product product = DataStore.getProduct(id);
        if (product == null) {
            request.sendJson(404, "{\"error\":\"Unknown product\"}");
            return;
        }

        String response = "<html><body>"
                + "<h1>" + product.name + "</h1>"
                + "<p>" + product.description + "</p>"
                + "<p>Product id: " + id + "</p>"
                + "<p>Price: " + product.price + "</p>"
                + "<p>Remaining inventory: " + product.inventory + "</p>"
                + "</body></html>";
        request.sendHtml(200, response);
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
