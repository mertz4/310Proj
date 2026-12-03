package com.bookstore.manager.api;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

public class ApiClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Gson gson = new Gson();
    private volatile String token;

    public void setToken(String token) {
        this.token = token;
    }

    public <T> CompletableFuture<T> get(String url, Class<T> type) {
        return send(HttpRequest.newBuilder(URI.create(url)).GET()).thenApply(body -> gson.fromJson(body, type));
    }

    public CompletableFuture<String> getText(String url) {
        return send(HttpRequest.newBuilder(URI.create(url)).GET());
    }

    public <T> CompletableFuture<T> post(String url, Object body, Class<T> type) {
        return withBody("POST", url, body, type);
    }

    public <T> CompletableFuture<T> patch(String url, Object body, Class<T> type) {
        return withBody("PATCH", url, body, type);
    }

    private <T> CompletableFuture<T> withBody(String method, String url, Object body, Class<T> type) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                                             : HttpRequest.BodyPublishers.ofString(gson.toJson(body)));
        return send(request).thenApply(reply -> type == null ? null : gson.fromJson(reply, type));
    }

    private CompletableFuture<String> send(HttpRequest.Builder request) {
        String current = token;
        if (current != null) {
            request.header("Authorization", "Bearer " + current);
        }
        return http.sendAsync(request.timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() >= 400) {
                        throw new ApiException(response.statusCode(), errorMessage(response));
                    }
                    return response.body();
                });
    }

    private String errorMessage(HttpResponse<String> response) {
        try {
            return gson.fromJson(response.body(), JsonObject.class).get("error").getAsString();
        } catch (JsonParseException | NullPointerException | IllegalStateException e) {
            return "Server error (" + response.statusCode() + ")";
        }
    }
}
