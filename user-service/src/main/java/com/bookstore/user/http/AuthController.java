package com.bookstore.user.http;

import com.bookstore.user.model.Role;
import com.bookstore.user.model.User;
import com.bookstore.user.service.AuthService;
import com.sun.net.httpserver.HttpExchange;

/**Translates HTTP requests into AuthService calls, and results into JSON responses. */
public final class AuthController {

    //----JSON shapes (request and response bodies) ----
    record RegisterRequest(String username, String email, String password) {}

    record LoginRequest(String username, String password) {}

    record UserResponse(long id, String username, String email, Role role) {
        static UserResponse from(User u) {
            return new UserResponse(u.id(), u.username(), u.email(), u.role());
        }
    }

    record LoginResponse(String token, UserResponse user) {}

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    /**POST /api/auth/register */
    public ApiResponse register(HttpExchange exchange) throws Exception {
        RegisterRequest req = Json.read(exchange, RegisterRequest.class);
        User user = auth.register(req.username(), req.email(), req.password());
        return ApiResponse.created(UserResponse.from(user));
    }

    /**POST /api/auth/login */
    public ApiResponse login(HttpExchange exchange) throws Exception {
        LoginRequest req = Json.read(exchange, LoginRequest.class);
        AuthService.LoginResult result = auth.login(req.username(), req.password());
        return ApiResponse.ok(new LoginResponse(result.token(), UserResponse.from(result.user())));
    }

    /**POST /api/auth/logout */
    public ApiResponse logout(HttpExchange exchange) throws Exception {
        auth.logout(Json.bearerToken(exchange));
        return ApiResponse.noContent();
    }

    /**GET /api/auth/me */
    public ApiResponse me(HttpExchange exchange) throws Exception {
        User user = auth.authenticate(Json.bearerToken(exchange));
        return ApiResponse.ok(UserResponse.from(user));
    }
}
