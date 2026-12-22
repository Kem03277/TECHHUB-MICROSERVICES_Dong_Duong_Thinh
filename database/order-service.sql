-- ==========================================
-- ORDER SERVICE
-- Database: techhub_order
-- Chạy file này trong phpMyAdmin hoặc MySQL
-- ==========================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS techhub_order
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE techhub_order;

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_name VARCHAR(255) NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    total_amount DECIMAL(15,2) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS order_details (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(15,2) NOT NULL,
    subtotal DECIMAL(15,2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_order_details_order_id (order_id),
    CONSTRAINT fk_order_details_order
        FOREIGN KEY (order_id) REFERENCES orders(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Dữ liệu mẫu minh họa một đơn hàng gồm 2 sản phẩm.
-- product_id chỉ lưu mã sản phẩm tham chiếu về mặt nghiệp vụ;
-- không tạo FK sang database techhub_product vì đây là database của service khác.
INSERT INTO orders
    (customer_name, customer_email, total_amount, created_at)
VALUES
    ('Nguyen Van B', 'b@gmail.com', 15350000.00, NOW(6));

SET @sample_order_id = LAST_INSERT_ID();

INSERT INTO order_details
    (order_id, product_id, product_name, quantity, unit_price, subtotal)
VALUES
    (@sample_order_id, 1, 'Laptop Dell Inspiron', 1, 15000000.00, 15000000.00),
    (@sample_order_id, 2, 'Chuột Logitech', 1, 350000.00, 350000.00);
