# DataGrip 初始化与验收

## 连接现有 MySQL

1. 在开始菜单搜索并打开 DataGrip。通过菜单 **View → Tool Windows → Database Explorer** 打开数据库面板（中文界面名称可能显示为“数据库资源管理器”）。
2. 选择此前连接本机 MySQL 的数据源。在 **Data Source Properties** 中核对 Host 127.0.0.1、Port 3306 及管理账号。点击 **Test Connection**。使用 DataGrip 的密码框或现有本机安全存储。
3. 成功时对话框显示连接成功及 MySQL 版本。若提示 Access denied，检查所选账号和密码。若连接超时，检查 MySQL80 服务和端口。DataGrip 自身的界面登录结果需要在本机确认。
4. 在数据源上右键 **New → Query Console**。粘贴下面查询，选中执行（默认 Ctrl+Enter）。查看账号能否创建项目库及是否有授权权限，连接成功只说明账号可以登录。

```sql
SELECT VERSION(), CURRENT_USER();
SHOW GRANTS;
SHOW DATABASES LIKE 'inventory_management';
```

如果项目库已出现，先选择它，执行 SHOW TABLES 并检查现有结构与数据。来源不明或结构不一致时停止，避免覆盖。确认库不存在、库为空，或已有明确由本项目创建的完整结构后，再执行初始化。

## 用管理数据源导入

在 IDEA 或 DataGrip 打开项目 sql/init.sql。在 DataGrip 的数据库面板右键管理数据源，选择 **SQL Scripts → Run SQL Script**，选择该文件，或打开文件后在工具栏选择同一个管理数据源，使用 **Run SQL Script** 执行整个文件。请让脚本遇错停止。若在会话中报错，请执行 ROLLBACK 并关闭该控制台，再检查错误后处理。DDL 不参与演示数据事务。

结果中出现 SEED_APPLIED 表示导入完成，SEED_SKIPPED_NONEMPTY 表示库已有数据，种子写入已跳过。SEED_LOCK_UNAVAILABLE 表示有并发初始化或未拿到命名锁，应等另一个导入结束。随后执行 sql/03-verify.sql，预期六表、七条 FK，库存差异和孤立记录全部为 0。空库首次导入的记录数依次为 sys_user 3、category 6、supplier 8、product 36、stock_in 36、stock_out 36。

命令行备选。在项目根目录打开 PowerShell，逐条执行以下命令。MySQL 命令行以批处理方式读取项目内相对路径，遇错返回非零退出码，密码在隐藏提示中输入。将 root 换成已有管理账号。第一条成功后再运行第二条。

```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -h 127.0.0.1 -P 3306 -u root -p --batch --default-character-set=utf8mb4 '--execute=source sql/init.sql'
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -h 127.0.0.1 -P 3306 -u root -p --batch --default-character-set=utf8mb4 '--execute=source sql/03-verify.sql'
```

## 配置项目应用账号

在同一个管理查询控制台确认账号不存在。查询返回 1141 表示该主机匹配项不存在；若现有账号来源不明，应先检查，不修改它的凭据或权限。

```sql
SHOW GRANTS FOR 'inventory_app'@'127.0.0.1';
CREATE USER 'inventory_app'@'127.0.0.1' IDENTIFIED BY RANDOM PASSWORD;
```

只在本地查看并安全保存随机密码，随后运行 sql/04-app-grants.sql。为 inventory_app 新建一个本机数据源或用本地终端登录核对权限。SHOW GRANTS 应显示全局 USAGE 和项目六表权限，应用账号没有全局管理、DDL 或历史 UPDATE/DELETE 权限。把应用账号凭据交给 Spring Boot 的本地配置，应用账号与数据库管理账号、系统演示账号独立。

## 刷新和日常查看

1. 右键数据源选择 **Synchronize/Refresh**。若看不到项目库，打开数据源属性的 **Schemas** 页签，选中 inventory_management，应用后再刷新。
2. 展开 **inventory_management → Tables**，核对六张表。选择一张表使用 **Go to DDL** 查看建表结构，或展开 **Columns / Keys / Indexes** 查看明细。浏览 sys_user 时只通过下方白名单查询读取所需字段。
3. 在项目数据库节点右键 **New → Query Console**。执行下面语句查看库存与历史，或将 sql/03-verify.sql 用于只读核对。

```sql
USE inventory_management;
SHOW TABLES;
SELECT COUNT(*) AS product_count FROM product;
SELECT * FROM category ORDER BY id;
SELECT * FROM product ORDER BY id LIMIT 10;
SELECT * FROM stock_in ORDER BY created_at DESC, id DESC LIMIT 10;
SELECT * FROM stock_out ORDER BY created_at DESC, id DESC LIMIT 10;
SELECT id, username, real_name, role, status FROM sys_user ORDER BY id;
```

库存样例 P001、P002、P003、P004 的库存分别为 100、10、5、0，阈值均为10，状态依次为正常、不足、不足、缺货。P036 为停用商品。

界面入口可对照 JetBrains 官方 [数据源设置](https://www.jetbrains.com/help/datagrip/managing-data-sources.html) 与 [运行 SQL 文件](https://www.jetbrains.com/help/datagrip/run-sql-files.html)。
