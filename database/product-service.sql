-- ==========================================
-- PRODUCT SERVICE
-- Database: techhub_product
-- Chạy file này trong phpMyAdmin hoặc MySQL
-- ==========================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS techhub_product
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE techhub_product;

CREATE TABLE IF NOT EXISTS products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    price DECIMAL(15,2) NOT NULL,
    stock INT NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Dữ liệu mẫu: import file này một lần trên database mới.
INSERT INTO products (name, description, price, stock)
VALUES
    ('Laptop Dell Inspiron', 'Laptop văn phòng 15 inch', 15000000.00, 10),
    ('Chuột Logitech', 'Chuột không dây', 350000.00, 20),
    ('Bàn phím cơ Keychron', 'Bàn phím cơ wireless', 2200000.00, 5);
