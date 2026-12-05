-- 商品库存管理系统 · 阶段三 · MySQL 8.0
-- 仅在新库、空库或已确认由本脚本初始化的库执行。
CREATE DATABASE IF NOT EXISTS inventory_management
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE inventory_management;
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(32) NOT NULL,
  password VARCHAR(100) NOT NULL COMMENT 'BCrypt',
  real_name VARCHAR(50) NOT NULL,
  role VARCHAR(5) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_user_username UNIQUE (username),
  CONSTRAINT ck_user_role CHECK (CAST(role AS BINARY) IN ('ADMIN', 'STAFF')),
  CONSTRAINT ck_user_status CHECK (status IN (0, 1)),
  KEY ix_user_role_status_id (role, status, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS category (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(60) NOT NULL,
  description VARCHAR(255) DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_category_name UNIQUE (name),
  CONSTRAINT ck_category_status CHECK (status IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS supplier (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  contact_person VARCHAR(50) DEFAULT NULL,
  phone VARCHAR(30) DEFAULT NULL,
  address VARCHAR(255) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_supplier_name UNIQUE (name),
  CONSTRAINT ck_supplier_status CHECK (status IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS product (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  product_code VARCHAR(32) NOT NULL,
  name VARCHAR(100) NOT NULL,
  category_id BIGINT NOT NULL,
  supplier_id BIGINT DEFAULT NULL,
  specification VARCHAR(100) DEFAULT NULL,
  unit VARCHAR(20) NOT NULL,
  purchase_price DECIMAL(12,2) NOT NULL,
  sale_price DECIMAL(12,2) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  warning_stock INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_product_code UNIQUE (product_code),
  CONSTRAINT ck_product_purchase_price CHECK (purchase_price >= 0),
  CONSTRAINT ck_product_sale_price CHECK (sale_price >= 0),
  CONSTRAINT ck_product_stock CHECK (stock >= 0),
  CONSTRAINT ck_product_warning CHECK (warning_stock >= 0),
  CONSTRAINT ck_product_status CHECK (status IN (0, 1)),
  KEY ix_product_category_status_id (category_id, status, id),
  KEY ix_product_supplier (supplier_id),
  KEY ix_product_status_id (status, id),
  CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_product_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS stock_in (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  record_no CHAR(35) NOT NULL,
  product_id BIGINT NOT NULL,
  supplier_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  operator_id BIGINT NOT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_stock_in_no UNIQUE (record_no),
  CONSTRAINT ck_stock_in_quantity CHECK (quantity > 0),
  KEY ix_stock_in_product_at_id (product_id, created_at, id),
  KEY ix_stock_in_at_id (created_at, id),
  KEY ix_stock_in_supplier (supplier_id),
  KEY ix_stock_in_operator (operator_id),
  CONSTRAINT fk_stock_in_product FOREIGN KEY (product_id) REFERENCES product (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_stock_in_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_stock_in_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS stock_out (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  record_no CHAR(36) NOT NULL,
  product_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  operator_id BIGINT NOT NULL,
  reason VARCHAR(100) NOT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_stock_out_no UNIQUE (record_no),
  CONSTRAINT ck_stock_out_quantity CHECK (quantity > 0),
  KEY ix_stock_out_product_at_id (product_id, created_at, id),
  KEY ix_stock_out_at_id (created_at, id),
  KEY ix_stock_out_operator (operator_id),
  CONSTRAINT fk_stock_out_product FOREIGN KEY (product_id) REFERENCES product (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_stock_out_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
