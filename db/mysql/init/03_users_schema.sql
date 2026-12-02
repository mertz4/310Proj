-- wwned by the User Service (java)
USE bookstore_users;

CREATE TABLE users (
    id             INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(50)  NOT NULL UNIQUE,
    email          VARCHAR(255) NOT NULL UNIQUE,
    password_hash  CHAR(60)     NOT NULL,                 -- bcrypt output is always 60 chars (N3)
    role           ENUM('CUSTOMER', 'MANAGER') NOT NULL DEFAULT 'CUSTOMER',  -- FR11 / N5
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- a row exists for as long as the user is logged in (FR2); logout deletes it.
-- only a SHA-256 hash of the token is stored, so a leaked table can't be used to log in.
CREATE TABLE sessions (
    token_hash  CHAR(64)     NOT NULL PRIMARY KEY,
    user_id     INT UNSIGNED NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- seed accounts for testing
-- manager / manager123 
-- alice   / alice123 
INSERT INTO users (username, email, password_hash, role) VALUES
    ('manager', 'manager@bookstore.local', '$2a$12$phgBq2FD/LJ8MZZgnrapCe8PKfuEl3v1RK9bEgXi9ATPK4pxEJV1O', 'MANAGER'),
    ('alice',   'alice@example.com',       '$2a$12$0WakpU52l3fd7n1j9gBnXuFL56y3T/9wjGTtIhnrTRt6wukRi7Iq6', 'CUSTOMER');
