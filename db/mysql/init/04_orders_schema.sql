USE bookstore_orders;

#user_id points at bookstore_users.users.id
CREATE TABLE orders (
    id                 INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id            INT UNSIGNED  NOT NULL,
    customer_username  VARCHAR(50)   NOT NULL,
    total_amount       DECIMAL(10,2) NOT NULL,
    payment_status     ENUM('PENDING', 'PAID') NOT NULL DEFAULT 'PENDING',
    bill_file          VARCHAR(255)  NULL,
    created_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_orders_user (user_id),
    INDEX idx_orders_created (created_at)
);

#title, author and price are copied at purchase time so old bills stay correct
CREATE TABLE order_items (
    id           INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    order_id     INT UNSIGNED  NOT NULL,
    book_id      CHAR(24)      NOT NULL,
    title        VARCHAR(255)  NOT NULL,
    author       VARCHAR(255)  NOT NULL,
    type         ENUM('BUY', 'RENT') NOT NULL,
    unit_price   DECIMAL(10,2) NOT NULL,
    quantity     INT UNSIGNED  NOT NULL CHECK (quantity > 0),
    due_date     DATE          NULL,
    returned_at  TIMESTAMP     NULL,
    CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT chk_rent_due CHECK ((type = 'RENT') = (due_date IS NOT NULL)),
    INDEX idx_items_book (book_id)
);
