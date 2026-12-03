package com.bookstore.customer.model;

public record OrderItem(int id, String bookId, String title, String author, String type, double unitPrice,
                        int quantity, double lineTotal, String dueDate, String returnedAt, boolean overdue) {
}
