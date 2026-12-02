package com.bookstore.user.model;

/** One row of the users table. The password hash never leaves the service (see AuthController.UserResponse). */
public record User(long id, String username, String email, String passwordHash, Role role) {
}
