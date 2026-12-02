-- one MySQL server, two independent databases: each backend service owns its own.
-- the user service never reads orders, and the order service never reads users.

CREATE DATABASE IF NOT EXISTS bookstore_users  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS bookstore_orders CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
