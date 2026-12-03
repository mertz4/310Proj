package com.bookstore.user.model;

public record User(long id, String username, String email, String passwordHash, Role role) {
}
