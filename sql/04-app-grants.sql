-- 在管理连接运行。仅作用于项目数据库。
-- 首次执行前先确认 inventory_app@127.0.0.1 尚未存在。
-- CREATE USER 'inventory_app'@'127.0.0.1' IDENTIFIED BY RANDOM PASSWORD;
-- 在本地安全保存生成的密码，再运行以下授权。
GRANT SELECT, INSERT, UPDATE ON inventory_management.sys_user TO 'inventory_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON inventory_management.category TO 'inventory_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON inventory_management.supplier TO 'inventory_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON inventory_management.product TO 'inventory_app'@'127.0.0.1';
GRANT SELECT, INSERT ON inventory_management.stock_in TO 'inventory_app'@'127.0.0.1';
GRANT SELECT, INSERT ON inventory_management.stock_out TO 'inventory_app'@'127.0.0.1';
