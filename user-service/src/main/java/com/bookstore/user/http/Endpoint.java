package com.bookstore.user.http;

import com.bookstore.user.service.ServiceException;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;

/**
 * Adapts one controller method to HttpServer. Handles what every route needs:
 * exact path match, allowed HTTP method, turning exceptions into JSON errors, and a log line.
 */
public final class Endpoint implements HttpHandler {

    @FunctionalInterface
    public interface Action {
        ApiResponse handle(HttpExchange exchange) throws Exception;
    }

    private final String method;
    private final Action action;

    public Endpoint(String method, Action action) {
        this.method = method;
        this.action = action;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        long start = System.nanoTime();
        ApiResponse response;
        try {
            //createContext matches by prefix, so "/api/auth/me" would also catch "/api/auth/meow"
            if (!exchange.getRequestURI().getPath().equals(exchange.getHttpContext().getPath())) {
                response = ApiResponse.error(404, "Not found");
            } else if (!exchange.getRequestMethod().equalsIgnoreCase(method)) {
                response = ApiResponse.error(405, "Method not allowed, use " + method);
            } else {
                response = action.handle(exchange);
            }
        } catch (ServiceException e) {
            response = ApiResponse.error(statusFor(e.kind()), e.getMessage());
        } catch (JsonParseException e) {
            response = ApiResponse.error(400, "Request body is not valid JSON");
        } catch (Exception e) {
            e.printStackTrace();
            response = ApiResponse.error(500, "Internal server error");
        }

        Json.send(exchange, response);
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.printf("%s %s -> %d (%d ms)%n",
                exchange.getRequestMethod(), exchange.getRequestURI().getPath(), response.status(), ms);
    }

    private static int statusFor(ServiceException.Kind kind) {
        return switch (kind) {
            case INVALID_INPUT -> 400;
            case UNAUTHORIZED -> 401;
            case CONFLICT -> 409;
        };
    }
}
