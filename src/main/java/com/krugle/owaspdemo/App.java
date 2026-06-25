package com.krugle.owaspdemo;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class App {
    private App() {
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;

        DataStore.initialize();

        AuditService audit = new AuditService();
        CryptoService crypto = new CryptoService(audit);
        Router router = new Router(true);

        new AuthController(crypto, audit).register(router);
        new CatalogController(audit).register(router);
        new OrderController(crypto, audit).register(router);
        new AdminController(audit).register(router);
        new FileOpsController(audit).register(router);
        new IntegrityService(audit).register(router);

        router.get("/health", request -> request.sendJson(
                200,
                "{\"status\":\"UP\",\"debug\":true,\"reports\":"
                        + Models.toJsonArray(DataStore.listReportNames())
                        + "}"));
        router.get("/debug/error", request -> {
            // OWASP-2021:A05 Security Misconfiguration
            // OWASP-2025:A10 Mishandling of Exceptional Conditions
            throw new NullPointerException("Debug route intentionally throws to leak stack traces");
        });

        ExecutorService executor = Executors.newCachedThreadPool();
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("OWASP demo app listening on http://127.0.0.1:" + port);
            while (true) {
                Socket client = serverSocket.accept();
                executor.submit(() -> router.handle(client));
            }
        }
    }
}
