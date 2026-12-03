package com.bookstore.manager.api;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.bookstore.manager.model.Book;
import com.bookstore.manager.model.Order;
import com.bookstore.manager.model.SalesReport;
import com.bookstore.manager.model.Session;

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

    public CompletableFuture<Void> logout() {
        return client.post(USERS + "/api/auth/logout", null, Void.class)
                .whenComplete((ignored, error) -> client.setToken(null));
    }

    public CompletableFuture<List<Book>> searchBooks(String keyword) {
        String q = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        return client.get(BOOKS + "/api/books?q=" + q, BookList.class).thenApply(BookList::books);
    }

    public CompletableFuture<Book> addBook(Map<String, Object> fields) {
        return client.post(BOOKS + "/api/books", fields, Book.class);
    }

    public CompletableFuture<Book> updateBook(String id, Map<String, Object> fields) {
        return client.patch(BOOKS + "/api/books/" + id, fields, Book.class);
    }

    //status null means every order
    public CompletableFuture<List<Order>> orders(String status) {
        String url = ORDERS + "/api/orders" + (status == null ? "" : "?status=" + status);
        return client.get(url, OrderList.class).thenApply(OrderList::orders);
    }

    public CompletableFuture<Order> setPaymentStatus(int orderId, String status) {
        return client.patch(ORDERS + "/api/orders/" + orderId, Map.of("paymentStatus", status), Order.class);
    }

    public CompletableFuture<Order> returnRental(int orderId, int itemId) {
        return client.post(ORDERS + "/api/orders/" + orderId + "/items/" + itemId + "/return", null, Order.class);
    }

    public CompletableFuture<String> bill(int orderId) {
        return client.getText(ORDERS + "/api/orders/" + orderId + "/bill");
    }

    public CompletableFuture<SalesReport> salesReport(LocalDate from, LocalDate to) {
        return client.get(ORDERS + "/api/reports/sales?from=" + from + "&to=" + to, SalesReport.class);
    }
}
