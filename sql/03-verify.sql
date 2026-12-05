-- 只读验收查询。不显示密码哈希或真实凭据。
USE inventory_management;
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;

SELECT table_name, engine, table_collation
FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
ORDER BY table_name;

SELECT table_name, constraint_name, referenced_table_name, update_rule, delete_rule
FROM information_schema.referential_constraints
WHERE constraint_schema = DATABASE()
ORDER BY table_name, constraint_name;

SELECT 'sys_user' AS table_name, COUNT(*) AS row_count FROM sys_user
UNION ALL SELECT 'category', COUNT(*) FROM category
UNION ALL SELECT 'supplier', COUNT(*) FROM supplier
UNION ALL SELECT 'product', COUNT(*) FROM product
UNION ALL SELECT 'stock_in', COUNT(*) FROM stock_in
UNION ALL SELECT 'stock_out', COUNT(*) FROM stock_out;

SELECT COUNT(*) AS stock_mismatches
FROM product p
LEFT JOIN (SELECT product_id, SUM(quantity) AS qty FROM stock_in GROUP BY product_id) i ON i.product_id = p.id
LEFT JOIN (SELECT product_id, SUM(quantity) AS qty FROM stock_out GROUP BY product_id) o ON o.product_id = p.id
WHERE p.stock <> COALESCE(i.qty, 0) - COALESCE(o.qty, 0);

SELECT 'product.category' AS relation_name, COUNT(*) AS orphan_rows
FROM product p LEFT JOIN category c ON c.id = p.category_id WHERE c.id IS NULL
UNION ALL SELECT 'product.supplier', COUNT(*)
FROM product p LEFT JOIN supplier s ON s.id = p.supplier_id WHERE p.supplier_id IS NOT NULL AND s.id IS NULL
UNION ALL SELECT 'stock_in.product', COUNT(*)
FROM stock_in i LEFT JOIN product p ON p.id = i.product_id WHERE p.id IS NULL
UNION ALL SELECT 'stock_in.supplier', COUNT(*)
FROM stock_in i LEFT JOIN supplier s ON s.id = i.supplier_id WHERE s.id IS NULL
UNION ALL SELECT 'stock_in.operator', COUNT(*)
FROM stock_in i LEFT JOIN sys_user u ON u.id = i.operator_id WHERE u.id IS NULL
UNION ALL SELECT 'stock_out.product', COUNT(*)
FROM stock_out o LEFT JOIN product p ON p.id = o.product_id WHERE p.id IS NULL
UNION ALL SELECT 'stock_out.operator', COUNT(*)
FROM stock_out o LEFT JOIN sys_user u ON u.id = o.operator_id WHERE u.id IS NULL;

SELECT product_code, name, stock, warning_stock, status,
       CASE WHEN stock = 0 THEN 'OUT_OF_STOCK'
            WHEN stock <= warning_stock THEN 'LOW'
            ELSE 'NORMAL' END AS stock_status
FROM product
WHERE product_code IN ('P001', 'P002', 'P003', 'P004', 'P036')
ORDER BY product_code;

SELECT DATE(created_at) AS business_date, SUM(quantity) AS quantity, 'IN' AS direction
FROM stock_in GROUP BY DATE(created_at)
UNION ALL
SELECT DATE(created_at), SUM(quantity), 'OUT'
FROM stock_out GROUP BY DATE(created_at)
ORDER BY business_date, direction;
