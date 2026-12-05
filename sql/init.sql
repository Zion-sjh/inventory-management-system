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

-- 公开演示数据，仅用于演示库。请在停用业务写入的情况下初始化。
USE inventory_management;
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;
SET @inventory_previous_tz = @@session.time_zone;
SET SESSION time_zone = '+08:00';
SET @inventory_seed_lock = GET_LOCK('inventory_management.seed', 10);

START TRANSACTION;
-- 六张表均为空才初始化。命名锁串行化同一服务器上的导入。
SET @inventory_seed = IF(
  @inventory_seed_lock = 1
  AND NOT EXISTS (SELECT 1 FROM sys_user)
  AND NOT EXISTS (SELECT 1 FROM category)
  AND NOT EXISTS (SELECT 1 FROM supplier)
  AND NOT EXISTS (SELECT 1 FROM product)
  AND NOT EXISTS (SELECT 1 FROM stock_in)
  AND NOT EXISTS (SELECT 1 FROM stock_out), 1, 0);

INSERT INTO sys_user (id, username, password, real_name, role)
SELECT id, username, password_hash, real_name, role FROM (
VALUES
  ROW(1, 'demo_admin', '$2a$10$aHuKLa0ZkuME8OHJguq4o.UgOPfIzv4qf62/7B9SEqixspat2Ly1S', '演示管理员', 'ADMIN'),
  ROW(2, 'demo_staff', '$2a$10$E/OWkDZN4x4BngvGnNLUx.ZNhuA6H9lkEPPN9v43bwhAtaWYGh9k.', '演示仓管员甲', 'STAFF'),
  ROW(3, 'demo_staff2', '$2a$10$i3byzmQ2crTZQa19mDEgxOQcLXR228Mtdi7yrgT9uXV3KEFIGqbK6', '演示仓管员乙', 'STAFF')
) AS demo(id, username, password_hash, real_name, role)
WHERE @inventory_seed = 1;

INSERT INTO category (id, name, description)
SELECT id, name, '课程设计演示分类' FROM (
VALUES
  ROW(1, '电脑配件'),
  ROW(2, '办公用品'),
  ROW(3, '数码产品'),
  ROW(4, '生活用品'),
  ROW(5, '网络设备'),
  ROW(6, '线材及附件')
) AS demo(id, name)
WHERE @inventory_seed = 1;

INSERT INTO supplier (id, name, contact_person, address, remark)
SELECT id, CONCAT('示例供应商', label), CONCAT('虚构联系人', label), CONCAT('示例市教学路', id, '号'), '虚构演示资料'
FROM (
VALUES
  ROW(1, '甲'),
  ROW(2, '乙'),
  ROW(3, '丙'),
  ROW(4, '丁'),
  ROW(5, '戊'),
  ROW(6, '己'),
  ROW(7, '庚'),
  ROW(8, '辛')
) AS demo(id, label)
WHERE @inventory_seed = 1;

INSERT INTO product (id, product_code, name, category_id, supplier_id,
                     specification, unit, purchase_price, sale_price, warning_stock, status)
SELECT id, code, name, category_id, supplier_id, specification, unit, purchase_price, sale_price, 10, status
FROM (
VALUES
  ROW(1, 'P001', '机械键盘', 1, 1, '标准款', '件', '12.00', '18.50', 1),
  ROW(2, 'P002', '无线鼠标', 1, 2, '标准款', '件', '14.00', '21.50', 1),
  ROW(3, 'P003', '内存条', 1, 3, '标准款', '件', '16.00', '24.50', 1),
  ROW(4, 'P004', '固态硬盘', 1, 4, '标准款', '件', '18.00', '27.50', 1),
  ROW(5, 'P005', '屏幕支架', 1, 5, '标准款', '件', '20.00', '30.50', 1),
  ROW(6, 'P006', 'USB集线器', 1, 6, '标准款', '件', '22.00', '33.50', 1),
  ROW(7, 'P007', '笔记本', 2, 7, '标准款', '件', '24.00', '36.50', 1),
  ROW(8, 'P008', '中性笔', 2, 8, '标准款', '件', '26.00', '39.50', 1),
  ROW(9, 'P009', '文件夹', 2, NULL, '标准款', '件', '28.00', '42.50', 1),
  ROW(10, 'P010', '订书机', 2, 2, '标准款', '件', '30.00', '45.50', 1),
  ROW(11, 'P011', '便签纸', 2, 3, '标准款', '件', '32.00', '48.50', 1),
  ROW(12, 'P012', '档案盒', 2, 4, '标准款', '件', '34.00', '51.50', 1),
  ROW(13, 'P013', '蓝牙耳机', 3, 5, '标准款', '件', '36.00', '54.50', 1),
  ROW(14, 'P014', '充电宝', 3, 6, '标准款', '件', '38.00', '57.50', 1),
  ROW(15, 'P015', '移动硬盘', 3, 7, '标准款', '件', '40.00', '60.50', 1),
  ROW(16, 'P016', '数码相机包', 3, 8, '标准款', '件', '42.00', '63.50', 1),
  ROW(17, 'P017', '读卡器', 3, 1, '标准款', '件', '44.00', '66.50', 1),
  ROW(18, 'P018', '手机支架', 3, NULL, '标准款', '件', '46.00', '69.50', 1),
  ROW(19, 'P019', '保温杯', 4, 3, '标准款', '件', '48.00', '72.50', 1),
  ROW(20, 'P020', '收纳盒', 4, 4, '标准款', '件', '50.00', '75.50', 1),
  ROW(21, 'P021', '折叠伞', 4, 5, '标准款', '件', '52.00', '78.50', 1),
  ROW(22, 'P022', '台灯', 4, 6, '标准款', '件', '54.00', '81.50', 1),
  ROW(23, 'P023', '水杯', 4, 7, '标准款', '件', '56.00', '84.50', 1),
  ROW(24, 'P024', '纸巾', 4, 8, '标准款', '件', '58.00', '87.50', 1),
  ROW(25, 'P025', '无线网卡', 5, 1, '标准款', '件', '60.00', '90.50', 1),
  ROW(26, 'P026', '千兆交换机', 5, 2, '标准款', '件', '62.00', '93.50', 1),
  ROW(27, 'P027', '网线', 5, NULL, '标准款', '件', '64.00', '96.50', 1),
  ROW(28, 'P028', '无线路由器', 5, 4, '标准款', '件', '66.00', '99.50', 1),
  ROW(29, 'P029', '网线钳', 5, 5, '标准款', '件', '68.00', '102.50', 1),
  ROW(30, 'P030', '光纤跳线', 5, 6, '标准款', '件', '70.00', '105.50', 1),
  ROW(31, 'P031', '数据线', 6, 7, '标准款', '件', '72.00', '108.50', 1),
  ROW(32, 'P032', '显示器线', 6, 8, '标准款', '件', '74.00', '111.50', 1),
  ROW(33, 'P033', '插线板', 6, 1, '标准款', '件', '76.00', '114.50', 1),
  ROW(34, 'P034', '电源适配器', 6, 2, '标准款', '件', '78.00', '117.50', 1),
  ROW(35, 'P035', '转接头', 6, 3, '标准款', '件', '80.00', '120.50', 1),
  ROW(36, 'P036', '束线带', 6, NULL, '标准款', '件', '82.00', '123.50', 0)
) AS demo(id, code, name, category_id, supplier_id, specification, unit, purchase_price, sale_price, status)
WHERE @inventory_seed = 1;

-- 确定性演示记录号。版本位和变体位符合业务请求 UUID 格式。
INSERT INTO stock_in (record_no, product_id, supplier_id, quantity, operator_id, remark, created_at)
SELECT CONCAT('IN-00000000000040008000', LPAD(LOWER(HEX(id)), 12, '0')),
       id, COALESCE(supplier_id, 1), 120 + MOD(id, 7), 2 + MOD(id, 2),
       '演示采购入库', DATE_SUB(CURRENT_DATE(), INTERVAL MOD(id - 1, 7) DAY) + INTERVAL 9 HOUR
FROM product WHERE @inventory_seed = 1;

INSERT INTO stock_out (record_no, product_id, quantity, operator_id, reason, remark, created_at)
SELECT CONCAT('OUT-00000000000040008000', LPAD(LOWER(HEX(product.id)), 12, '0')),
       product.id,
       stock_in.quantity - CASE product.id WHEN 1 THEN 100 WHEN 2 THEN 10 WHEN 3 THEN 5
                                          WHEN 4 THEN 0 ELSE 20 + MOD(product.id * 3, 70) END,
       2 + MOD(product.id + 1, 2), '演示销售', '虚构历史记录',
       DATE_SUB(CURRENT_DATE(), INTERVAL MOD(product.id - 1, 7) DAY) + INTERVAL 14 HOUR
FROM product JOIN stock_in ON stock_in.product_id = product.id
WHERE @inventory_seed = 1;

-- 导入期间从历史流水计算余额。运行中的库存更新由后续业务 Service 处理。
UPDATE product p
LEFT JOIN (SELECT product_id, SUM(quantity) AS qty FROM stock_in GROUP BY product_id) i ON i.product_id = p.id
LEFT JOIN (SELECT product_id, SUM(quantity) AS qty FROM stock_out GROUP BY product_id) o ON o.product_id = p.id
SET p.stock = COALESCE(i.qty, 0) - COALESCE(o.qty, 0)
WHERE @inventory_seed = 1;

COMMIT;
SELECT CASE
    WHEN COALESCE(@inventory_seed_lock, 0) <> 1 THEN 'SEED_LOCK_UNAVAILABLE'
    WHEN @inventory_seed = 1 THEN 'SEED_APPLIED'
    ELSE 'SEED_SKIPPED_NONEMPTY'
  END AS seed_result, IF(@inventory_seed_lock = 1, RELEASE_LOCK('inventory_management.seed'), NULL) AS lock_released;
SET SESSION time_zone = @inventory_previous_tz;
