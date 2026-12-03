#one mysql server but each service gets its own database and never reads the other's

CREATE DATABASE IF NOT EXISTS bookstore_users  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS bookstore_orders CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
