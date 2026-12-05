# 商品库存管理系统

阶段四后端已完成，共 32 项接口，覆盖登录授权、用户管理、主数据维护、出入库、库存预警、历史记录和首页统计。业务页面待阶段五联调。本机 MySQL 8.0.45 的 3306 实例已初始化 inventory_management，Spring Boot 正常模式使用专用应用账号连接并通过 MyBatis 查询验证。Vue 欢迎页通过开发代理读取真实健康状态。设计采用 ADMIN / STAFF 双角色、每笔一种商品、提交即记账；库存与流水同事务。

## 架构与技术栈

浏览器 → Vue 3.5.47 / Element Plus / Vue Router / ECharts → Axios / Vite 8.4.1 → Spring Boot 3.5.16（内置 Tomcat）→ 原生 MyBatis Starter 3.0.5 → MySQL 8.0.45。IDEA 打开项目根目录并导入 backend/pom.xml，Project SDK 选已有 JDK 21.0.10，编译目标 17，Maven 选 Wrapper 3.9.11。前端使用 Node 22.22.2 与 npm 10.9.7；DataGrip 管理 MySQL。

|路径|用途|
|---|---|
|frontend/|Vue 工程、锁文件、Vite 开发代理|
|backend/|Spring Boot 工程、Maven Wrapper、bootstrap 健康检查|
|sql/|建表、种子数据、完整初始化、只读验收及应用账号授权|
|docs/|项目文档、diagrams 设计源文件及 SVG、screenshots 运行截图|
|AGENTS.md|后续开发、权限与验收规范|

## 设计文档

|文档|文档|
|---|---|
|[可行性分析](docs/01-可行性分析.md)|[项目开发计划](docs/02-项目开发计划.md)|
|[系统需求与权限](docs/03-需求分析.md)|[概要设计与前端页面](docs/04-概要设计.md)|
|[详细设计与库存事务](docs/05-详细设计.md)|[六表设计与数据字典](docs/06-数据库设计.md)|
|[接口规范](docs/07-接口文档.md)|[软件测试计划](docs/08-软件测试.md)|
|[设计图索引](docs/diagrams/README.md)|[开发日志](docs/10-项目开发日志.md)|
|[DataGrip 与命令行操作](docs/09-DataGrip使用说明.md)|[后端核心代码阅读指南](docs/后端核心代码阅读指南.md)|

## 初始化与启动

当前设备已建库、导入种子并写入本地应用账号配置，直接执行正常模式启动即可。下方初始化步骤用于新设备或全新项目库。DataGrip 已有数据源刷新后，在 Schemas 中勾选 inventory_management，即可在 Tables 下查看六张表。

1. 用已有的 MySQL 管理连接检查登录权限及项目库状态。对新库按 [DataGrip 与命令行教程](docs/09-DataGrip使用说明.md) 执行 [init.sql](sql/init.sql)。它等于 [01-schema.sql](sql/01-schema.sql) 和 [02-seed.sql](sql/02-seed.sql) 顺序拼接，无外部路径依赖。用 [03-verify.sql](sql/03-verify.sql) 只读验收。已有来源不明或结构不同的库，先检查，不执行导入。
2. 由管理连接建立项目专用账号 inventory_app@127.0.0.1，并按 [04-app-grants.sql](sql/04-app-grants.sql) 授权。复制 backend/application-local.properties.example 为同目录 application-local.properties，填写本地应用账户密码。这个实际配置文件被 Git 忽略。IDEA 运行 Backend 时将工作目录设为 backend。
3. 正常运行模式是 Spring Boot 默认模式。配置项为 DB_HOST（默认 localhost）、DB_PORT（3306）、DB_NAME（inventory_management）、DB_USERNAME（inventory_app）、DB_PASSWORD（必填）。同机运行、按 127.0.0.1 授权时，示例配置显式选用该地址。也可在 IDE 的本地运行配置中设置进程环境变量。
4. 在 backend 执行下列启动命令。正常模式启动前执行数据库查询，连接或探针失败时中止启动。运行期间接不上数据库时，健康接口返回 HTTP 503、status DOWN。
5. 前端在 frontend 执行 npm ci、npm run dev，访问 http://localhost:5173。后端健康检查为 http://localhost:8080/api/health。

```powershell
# 正常模式
.\mvnw.cmd spring-boot:run
# 仅用于独立诊断 HTTP 的 bootstrap 模式，返回数据库未验证
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=bootstrap'
```

可执行包诊断启动仍支持在 backend 运行 java -jar target/inventory-backend-0.1.0.jar --spring.profiles.active=bootstrap。

## 验证

在 backend 执行 .\mvnw.cmd clean verify，默认运行 bootstrap 测试。启用 INVENTORY_MYSQL_TEST=true 可运行 3 项真实 MySQL 只读测试。完整 HTTP 写入测试执行 13 项，须先创建独立 MySQL 实例并导入种子。将 sql/init.sql 和 sql/04-app-grants.sql 中的库名替换为同一个 inventory_stage4_ 前缀测试库，配置 DB_HOST、非 3306 的 DB_PORT、DB_NAME、测试应用账号及凭据，再设置 INVENTORY_WRITE_TEST=true 和 INVENTORY_TEST_DATADIR（独立实例的数据目录）。隔离管理账号密码通过 INVENTORY_TEST_ADMIN_PASSWORD 本地提供。测试会校验实际库名、端口和数据目录。前端回归使用 npm ci 和 npm run build。

联调时先 GET /api/auth/csrf，再以 JSON POST /api/auth/login，成功后重新获取令牌。客户端保留同源 JSESSIONID，写请求带 X-CSRF-TOKEN。详见 [接口规范](docs/07-接口文档.md)。

演示账号只用于隔离演示数据。下列是随项目公开的示例密码，导入生成 BCrypt 哈希，尚无业务登录页。勿将这些示例复用于数据库用户或实际账号。

|系统演示账号|角色|公开演示密码|
|---|---|---|
|demo_admin|ADMIN|InventoryDemoAdmin!2026|
|demo_staff|STAFF|InventoryDemoStaff!2026|
|demo_staff2|STAFF|InventoryDemoStaff2!2026|

## 本机环境

Maven Wrapper 的项目级仓库为 HTTPS Maven Central。执行 npm ci 前先停止占用 node_modules 的本项目 Vite。前端开发可用 IDEA 内置终端。IDEA 可见界面的导入和锁问题仍由用户验证。阶段一和后续实测结果见 [开发日志](docs/10-项目开发日志.md)。
