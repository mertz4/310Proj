package com.bookstore.user.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.bookstore.user.model.Role;
import com.bookstore.user.model.User;
import com.bookstore.user.repository.SessionRepository;
import com.bookstore.user.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

public final class AuthService {

    public record LoginResult(String token, User user) {}

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.-]{3,50}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;   //bcrypt ignores anything past 72 bytes
    private static final int BCRYPT_COST = 12;          //2^12 rounds, the same cost as the seeded accounts

    private final UserRepository users;
    private final SessionRepository sessions;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, SessionRepository sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    //managers can't be created through the api, only customers
    public User register(String username, String email, String password) throws SQLException {
        username = trim(username);
        email = trim(email);

        if (!USERNAME.matcher(username).matches()) {
            throw ServiceException.invalidInput("Username must be 3-50 characters: letters, digits, '.', '_' or '-'");
        }
        if (email.length() > 255 || !EMAIL.matcher(email).matches()) {
            throw ServiceException.invalidInput("A valid email address is required");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw ServiceException.invalidInput("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw ServiceException.invalidInput("Password is too long");
        }
        if (users.findByUsername(username).isPresent()) {
            throw ServiceException.conflict("Username is already taken");
        }
        if (users.existsByEmail(email)) {
            throw ServiceException.conflict("Email is already registered");
        }

        String hash = BCrypt.withDefaults().hashToString(BCRYPT_COST, password.toCharArray());
        try {
            return users.insert(username, email, hash, Role.CUSTOMER);
        } catch (SQLIntegrityConstraintViolationException e) {
            //someone else registered the same name/email between our check and the insert
            throw ServiceException.conflict("Username or email is already registered");
        }
    }

    public LoginResult login(String username, String password) throws SQLException {
        if (trim(username).isEmpty() || password == null || password.isEmpty()) {
            throw ServiceException.invalidInput("Username and password are required");
        }

        User user = users.findByUsername(trim(username))
                .filter(u -> passwordMatches(password, u.passwordHash()))
                .orElseThrow(() -> ServiceException.unauthorized("Invalid username or password"));

        String token = newToken();
        sessions.create(sha256(token), user.id());
        return new LoginResult(token, user);
    }

    public void logout(String token) throws SQLException {
        if (!sessions.delete(sha256(token))) {
            throw ServiceException.unauthorized("Not logged in");
        }
    }

    public User authenticate(String token) throws SQLException {
        return sessions.findUser(sha256(token))
                .orElseThrow(() -> ServiceException.unauthorized("Invalid or expired session"));
    }

    private static boolean passwordMatches(String password, String hash) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return false;
        }
        return BCrypt.verifyer().verify(password.toCharArray(), hash).verified;
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available in the JDK", e);
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
