package com.bookstore.customer.api;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.bookstore.customer.model.Book;
import com.bookstore.customer.model.Cart;
import com.bookstore.customer.model.Order;
import com.bookstore.customer.model.Session;
import com.bookstore.customer.model.User;

//urls can be overridden with -DuserService=... -DbookService=... -DorderService=...
public class BookstoreApi {

    private static final String USERS = System.getProperty("userService", "http://localhost:8081");
    private static final String BOOKS = System.getProperty("bookService", "http://localhost:8082");
    private static final String ORDERS = System.getProperty("orderService", "http://localhost:8083");

    private record BookList(List<Book> books) {
    }

    private record OrderList(List<Order> orders) {
    }

    private final ApiClient client = new ApiClient();

    public CompletableFuture<Session> login(String username, String password) {
        return client.post(USERS + "/api/auth/login", Map.of("username", username, "password", password), Session.class)
                .thenApply(session -> {
                    client.setToken(session.token());
                    return session;
                });
    }

    public CompletableFuture<User> register(String username, String email, String password) {
        Map<String, String> body = Map.of("username", username, "email", email, "password", password);
        return client.post(USERS + "/api/auth/register", body, User.class);
    }

    public CompletableFuture<Void> logout() {
        return client.post(USERS + "/api/auth/logout", null, Void.class)
                .whenComplete((ignored, error) -> client.setToken(null));
    }

    public CompletableFuture<List<Book>> searchBooks(String keyword) {
        String q = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        return client.get(BOOKS + "/api/books?q=" + q, BookList.class).thenApply(BookList::books);
    }

    public CompletableFuture<Order> placeOrder(Cart cart) {
        return client.post(ORDERS + "/api/orders", cart.toRequest(), Order.class);
    }

    public CompletableFuture<List<Order>> myOrders() {
        return client.get(ORDERS + "/api/orders/mine", OrderList.class).thenApply(OrderList::orders);
    }

    public CompletableFuture<String> bill(int orderId) {
        return client.getText(ORDERS + "/api/orders/" + orderId + "/bill");
    }
}
