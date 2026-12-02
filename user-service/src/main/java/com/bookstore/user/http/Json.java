package com.bookstore.user.http;

import com.bookstore.user.service.ServiceException;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**Reading and writing JSON over an HttpExchange. */
final class Json {

    private static final Gson GSON = new Gson();

    private Json() {
    }

    /**Parses the request body into the given type. A missing body is a client error.*/
    static <T> T read(HttpExchange exchange, Class<T> type) throws IOException {
        try (Reader reader = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8)) {
            T value = GSON.fromJson(reader, type);
            if (value == null) {
                throw ServiceException.invalidInput("Request body is required");
            }
            return value;
        }
    }

    static void send(HttpExchange exchange, ApiResponse response) throws IOException {
        if (response.body() == null) {
            exchange.sendResponseHeaders(response.status(), -1);   
            exchange.close();
            return;
        }
        byte[] bytes = GSON.toJson(response.body()).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(response.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /**The token from an "Authorization: Bearer <token>" header.*/
    static String bearerToken(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ") || header.length() <= 7) {
            throw ServiceException.unauthorized("Missing or invalid Authorization header");
        }
        return header.substring(7).trim();
    }
}
