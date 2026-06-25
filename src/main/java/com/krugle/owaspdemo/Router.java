package com.krugle.owaspdemo;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Router {
    @FunctionalInterface
    public interface RouteHandler {
        void handle(Request request) throws Exception;
    }

    private final Map<String, RouteHandler> routes = new LinkedHashMap<>();
    private final boolean debug;

    public Router(boolean debug) {
        this.debug = debug;
    }

    public void get(String path, RouteHandler handler) {
        routes.put(routeKey("GET", path), handler);
    }

    public void post(String path, RouteHandler handler) {
        routes.put(routeKey("POST", path), handler);
    }

    public void handle(Socket socket) {
        try {
            Request request = Request.read(socket);
            if (request == null) {
                socket.close();
                return;
            }

            request.addResponseHeader("Access-Control-Allow-Origin", "*");
            request.addResponseHeader("Access-Control-Allow-Headers", "*");
            request.addResponseHeader("Server", "krugle-owasp-demo");

            if ("OPTIONS".equalsIgnoreCase(request.method())) {
                request.sendText(204, "");
                return;
            }

            RouteHandler handler = routes.get(routeKey(request.method(), request.path()));
            if (handler == null) {
                request.sendJson(404, "{\"error\":\"Unknown path\",\"path\":\"" + Models.json(request.path()) + "\"}");
                return;
            }

            try {
                handler.handle(request);
                if (!request.hasResponded()) {
                    request.sendJson(500, "{\"error\":\"Handler completed without a response\"}");
                }
            } catch (Exception ex) {
                handleException(request, ex);
            }
        } catch (Exception ex) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void handleException(Request request, Exception ex) throws IOException {
        if (!debug) {
            request.sendJson(500, "{\"error\":\"Internal Server Error\"}");
            return;
        }
        StringWriter writer = new StringWriter();
        ex.printStackTrace(new PrintWriter(writer));
        request.sendText(500, writer.toString());
    }

    private String routeKey(String method, String path) {
        return method.toUpperCase() + " " + path;
    }
}
