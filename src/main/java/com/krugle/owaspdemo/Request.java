package com.krugle.owaspdemo;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Request {
    private final Socket socket;
    private final OutputStream output;
    private final String method;
    private final String path;
    private final Map<String, String> headers;
    private final Map<String, List<String>> responseHeaders = new LinkedHashMap<>();
    private final Map<String, String> queryParams;
    private final Map<String, String> formParams;
    private final byte[] bodyBytes;
    private final String body;
    private boolean responded;

    private Request(
            Socket socket,
            OutputStream output,
            String method,
            String path,
            Map<String, String> headers,
            byte[] bodyBytes,
            String body) {
        this.socket = socket;
        this.output = output;
        this.method = method;
        this.path = path;
        this.headers = headers;
        this.bodyBytes = bodyBytes;
        this.body = body;
        this.queryParams = parseQuery(path);
        this.formParams = parseFormBody();
    }

    public static Request read(Socket socket) throws IOException {
        BufferedInputStream input = new BufferedInputStream(socket.getInputStream());
        String requestLine = readLine(input);
        if (requestLine == null || requestLine.isBlank()) {
            return null;
        }

        String[] requestParts = requestLine.split(" ");
        if (requestParts.length < 2) {
            throw new IOException("Malformed HTTP request line: " + requestLine);
        }

        Map<String, String> headers = new LinkedHashMap<>();
        String line;
        while ((line = readLine(input)) != null && !line.isEmpty()) {
            String[] pieces = line.split(":", 2);
            if (pieces.length == 2) {
                headers.put(pieces[0].trim().toLowerCase(), pieces[1].trim());
            }
        }

        int contentLength = 0;
        if (headers.containsKey("content-length")) {
            contentLength = Integer.parseInt(headers.get("content-length"));
        }

        byte[] bodyBytes = input.readNBytes(contentLength);
        String body = new String(bodyBytes, StandardCharsets.UTF_8);
        return new Request(socket, socket.getOutputStream(), requestParts[0], requestParts[1], headers, bodyBytes, body);
    }

    public String method() {
        return method;
    }

    public String path() {
        return URI.create(path).getPath();
    }

    public String body() {
        return body;
    }

    public byte[] bodyBytes() {
        return bodyBytes;
    }

    public String param(String name) {
        String fromQuery = queryParams.get(name);
        if (fromQuery != null) {
            return fromQuery;
        }
        return formParams.get(name);
    }

    public String header(String name) {
        return headers.get(name.toLowerCase());
    }

    public String cookie(String name) {
        String cookieHeader = header("cookie");
        if (cookieHeader == null) {
            return null;
        }
        for (String cookie : cookieHeader.split(";")) {
            String[] parts = cookie.trim().split("=", 2);
            if (parts.length == 2 && parts[0].equals(name)) {
                return parts[1];
            }
        }
        return null;
    }

    public void addResponseHeader(String name, String value) {
        responseHeaders.computeIfAbsent(name, ignored -> new ArrayList<>()).add(value);
    }

    public boolean hasResponded() {
        return responded;
    }

    public void sendJson(int code, String payload) throws IOException {
        sendBytes(code, "application/json; charset=utf-8", payload.getBytes(StandardCharsets.UTF_8));
    }

    public void sendHtml(int code, String payload) throws IOException {
        sendBytes(code, "text/html; charset=utf-8", payload.getBytes(StandardCharsets.UTF_8));
    }

    public void sendText(int code, String payload) throws IOException {
        sendBytes(code, "text/plain; charset=utf-8", payload.getBytes(StandardCharsets.UTF_8));
    }

    public void sendBytes(int code, String contentType, byte[] payload) throws IOException {
        if (responded) {
            return;
        }
        responded = true;

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        buffer.write(("HTTP/1.1 " + code + " " + statusText(code) + "\r\n").getBytes(StandardCharsets.UTF_8));
        buffer.write(("Content-Type: " + contentType + "\r\n").getBytes(StandardCharsets.UTF_8));
        buffer.write(("Content-Length: " + payload.length + "\r\n").getBytes(StandardCharsets.UTF_8));
        buffer.write("Connection: close\r\n".getBytes(StandardCharsets.UTF_8));

        for (Map.Entry<String, List<String>> header : responseHeaders.entrySet()) {
            for (String value : header.getValue()) {
                buffer.write((header.getKey() + ": " + value + "\r\n").getBytes(StandardCharsets.UTF_8));
            }
        }

        buffer.write("\r\n".getBytes(StandardCharsets.UTF_8));
        buffer.write(payload);
        output.write(buffer.toByteArray());
        output.flush();
        socket.close();
    }

    private Map<String, String> parseFormBody() {
        String contentType = header("content-type");
        if (contentType != null && contentType.contains("application/x-www-form-urlencoded")) {
            return parseKeyValuePairs(body);
        }
        return Map.of();
    }

    private Map<String, String> parseQuery(String target) {
        URI uri = URI.create(target);
        return parseKeyValuePairs(uri.getRawQuery());
    }

    private Map<String, String> parseKeyValuePairs(String raw) {
        if (raw == null || raw.isBlank()) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (String part : raw.split("&")) {
            String[] entry = part.split("=", 2);
            String key = decode(entry[0]);
            String value = entry.length > 1 ? decode(entry[1]) : "";
            result.put(key, value);
        }
        return result;
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String readLine(BufferedInputStream input) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int current;
        boolean sawCarriageReturn = false;
        while ((current = input.read()) != -1) {
            if (current == '\r') {
                sawCarriageReturn = true;
                continue;
            }
            if (current == '\n') {
                break;
            }
            if (sawCarriageReturn) {
                buffer.write('\r');
                sawCarriageReturn = false;
            }
            buffer.write(current);
        }

        if (current == -1 && buffer.size() == 0) {
            return null;
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private String statusText(int code) {
        return switch (code) {
            case 200 -> "OK";
            case 204 -> "No Content";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 500 -> "Internal Server Error";
            default -> "OK";
        };
    }
}
