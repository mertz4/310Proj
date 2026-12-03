package com.bookstore.manager.model;

import java.util.List;

public record Order(int id, String customerUsername, double totalAmount, String paymentStatus,
                    String createdAt, List<OrderItem> items) {
}
