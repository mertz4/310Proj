package com.bookstore.customer.model;

public record Book(String id, String title, String author, double price, int stock,
                   String isbn, String genre, Integer year) {
}
