-- owned by the Order & Billing Service (Python Flask).
USE bookstore_orders;

-- user_id refers to bookstore_users.users.id. It is not a foreign key because the two
-- databases belong to different services; the order service trusts the id it gets
-- from a validated session token.
CREATE TABLE orders (
    id                 INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,  -- the unique order ID on the bill
    user_id            INT UNSIGNED  NOT NULL,
    customer_username  VARCHAR(50)   NOT NULL,                   -- copied so the manager list needs no cross-service call
    total_amount       DECIMAL(10,2) NOT NULL,
    payment_status     ENUM('PENDING', 'PAID') NOT NULL DEFAULT 'PENDING',  -- FR13
    bill_file          VARCHAR(255)  NULL,                       -- path of the generated bill
    created_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_orders_user (user_id),        -- order history
    INDEX idx_orders_created (created_at)   -- sales report by time period
);

-- title, author and price are copied from the book at purchase time, so the bill and
-- the order history stay correct even if the book is later edited.
CREATE TABLE order_items (
    id          INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    order_id    INT UNSIGNED  NOT NULL,
    book_id     CHAR(24)      NOT NULL,     -- MongoDB ObjectId (hex) of the book
    title       VARCHAR(255)  NOT NULL,
    author      VARCHAR(255)  NOT NULL,
    unit_price  DECIMAL(10,2) NOT NULL,
    quantity    INT UNSIGNED  NOT NULL CHECK (quantity > 0),
    CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    INDEX idx_items_book (book_id)          -- best-seller report
);
