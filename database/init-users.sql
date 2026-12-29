-- Tạo tài khoản MySQL riêng cho từng microservice
CREATE USER IF NOT EXISTS 'product_user'@'%' IDENTIFIED BY 'product_pass';
GRANT ALL PRIVILEGES ON techhub_product.* TO 'product_user'@'%';

CREATE USER IF NOT EXISTS 'user_user'@'%' IDENTIFIED BY 'user_pass';
GRANT ALL PRIVILEGES ON techhub_user.* TO 'user_user'@'%';

CREATE USER IF NOT EXISTS 'order_user'@'%' IDENTIFIED BY 'order_pass';
GRANT ALL PRIVILEGES ON techhub_order.* TO 'order_user'@'%';

FLUSH PRIVILEGES;
