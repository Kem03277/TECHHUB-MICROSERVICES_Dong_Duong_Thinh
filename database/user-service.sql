-- ==========================================
-- USER SERVICE - LAB 2
-- Database: techhub_user
-- ==========================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS techhub_user
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE techhub_user;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO users (full_name, email, phone)
VALUES
    ('Nguyen Van A', 'a@gmail.com', '0900000001'),
    ('Tran Thi B', 'b@gmail.com', '0900000002');
