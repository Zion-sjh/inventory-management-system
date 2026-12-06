
# 商品库存管理系统

面向中小商家的单仓库商品库存管理系统。阶段七已完成全面测试与构建优化。Vue 的 9 个业务页面和 Spring Boot 的 32 项业务及认证接口均已重新验证。管理员维护主数据、库存和账号，仓管员查询商品、分类、供应商及库存，并登记出入库。每笔业务对应一种商品，提交即记账。库存更新与流水写入使用同一事务。

## 用 IDEA 打开项目

1. 在 IntelliJ IDEA 选择 **File → Open**，打开 `D:\software_engineering\inventory-management-system` 文件夹。在 Maven 工具窗口点击添加 Maven 项目，选中 `backend/pom.xml`。
2. 在 **File → Project Structure → Project** 将 Project SDK 设为已安装的 JDK 21.0.10。Java 编译目标 17 由 POM 固定。
3. 在 **Settings → Build, Execution, Deployment → Build Tools → Maven** 选择 Maven Wrapper。也可使用已验证的 Maven 3.9.11，避免选中旧 Maven。
4. 在 **View → Tool Windows → Terminal** 运行 `node -v` 与 `npm.cmd -v`，本机验收版本为 22.22.2 和 10.9.7。项目窗口展开 `frontend/src/views` 双击 .vue 文件。磁盘检查确认 IDEA 2026.1.2 发行目录包含 JavaScript、Node.js 与 Vue 插件。插件是否启用、许可状态以及交互式导入在 IDEA 窗口中确认。终端可以独立完成前端启动和构建。
5. 如用 IDEA 主类方式启动，建立 Spring Boot 或 Application 运行配置，主类为 `com.course.inventory.InventoryApplication`，模块选 backend，工作目录设为项目的 `backend`。确认配置使用 JDK 21，再运行。使用 Terminal 时执行“本机启动”中的命令。

|路径|用途|
|---|---|
|frontend/src/api、utils|Axios、接口方法、会话、页码和表单工具|
|frontend/src/router、layout|Vue Router、公共导航、权限菜单|
|frontend/src/views、components、assets|业务页面、可复用组件及样式|
|backend/|Spring Boot、原生 MyBatis XML、Maven Wrapper、JUnit|
|sql/|建库建表、种子、验收查询及最小应用权限|
|docs/|软件工程文档、设计图、测试记录、截图|
|AGENTS.md|后续开发、权限与验收规范|

## 架构与技术栈

浏览器 → Vue 3.5.47 / Element Plus 2.14.9 / Vue Router 4.6.4 / ECharts 6.1.0 → Axios 1.22.0 / Vite 8.4.1 → Spring Boot 3.5.16（内置 Tomcat）→ 原生 MyBatis Starter 3.0.5 → MySQL 8.0.45。前端使用 Node.js 22.22.2、npm 10.9.7 与 plugin-vue 6.1.1。IntelliJ IDEA 2026.1.2 用于开发，DataGrip 管理 MySQL。

## 本机启动

1. 在 DataGrip 连接 `localhost:3306`，刷新数据源，在 Schemas 中勾选 `inventory_management`，展开 Tables 可查看六张表。这台设备已建库、导入示例和配置应用账号。可在 PowerShell 执行 `Get-Service MySQL80` 查看服务。若已停止，可在有权限的本地终端执行 `Start-Service MySQL80`。
2. 在 IDEA 第一个终端启动后端。工作目录需是 `backend`，本机正常模式会读取已配置的本地属性，连接 MySQL 失败时会中止启动。

   ```powershell
   Set-Location 'D:\software_engineering\inventory-management-system\backend'
   .\mvnw.cmd spring-boot:run
   ```

3. 在第二个终端安装锁定依赖并启动 Vue。重新执行 `npm.cmd ci` 前先停止本项目的 Vite。

   ```powershell
   Set-Location 'D:\software_engineering\inventory-management-system\frontend'
   npm.cmd ci
   npm.cmd run dev
   ```

4. 用浏览器打开 [商品库存管理系统](http://localhost:5173)，使用下方的演示账号登录。Vite 将 `/api` 转到 8080。[后端健康检查](http://localhost:8080/api/health) 正常时返回 `status: UP` 和 `MySQL 已连接`。
5. 在各自终端按 Ctrl+C 停止开发服务。前端构建可在 `frontend` 执行 `npm.cmd run build`，产物位于 `frontend/dist`。若把产物部署到其他 Web 服务，需配置前端路由回退至 index.html，并保持同源转发 `/api`。

### Windows 便捷启动

确保 MySQL80 正在运行，本机数据库已配置，前端依赖已按锁文件安装。关闭此前由本项目占用 8080 和 5173 的服务，在项目根目录运行 `.\start-system.cmd`。启动器检查 JDK、Node.js、Maven Wrapper、MySQL80 和端口，启动后端后等待正常 MySQL 健康响应，再启动前端并打印访问地址。服务窗口会保留日志。

关闭时分别在两个新窗口按 Ctrl+C。若提示确认结束批处理，输入 Y。遇到端口占用，先核对脚本输出的 PID。MySQL80 继续运行。

### 新设备或全新项目库

用管理连接先检查现有库。按 [DataGrip 使用说明](docs/09-DataGrip使用说明.md) 对新库导入 [init.sql](sql/init.sql)，再用 [03-verify.sql](sql/03-verify.sql) 只读验收。`init.sql` 包含 `01-schema.sql` 与 `02-seed.sql`。现有演示库可直接使用，其他来源或结构不同的库需先核对。

按 [04-app-grants.sql](sql/04-app-grants.sql) 建立并授权 `inventory_app@127.0.0.1`。从 `backend/application-local.properties.example` 复制本地配置模板为同目录的 `application-local.properties`，填写项目应用账号的凭据。此本地文件由 Git 忽略。正常模式也接受 `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD` 环境变量。

单独诊断 HTTP 时，可在 `backend` 运行 `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=bootstrap'`。该模式显示数据库未验证。也可执行 `java -jar target/inventory-backend-0.1.0.jar --spring.profiles.active=bootstrap`。

### 公共演示账号

导入项目自带示例数据后，下列账号可在 Vue 登录页使用。密码由种子脚本存成 BCrypt 哈希，示例密码仅用于课程演示。

|系统演示账号|角色|公开演示密码|
|---|---|---|
|demo_admin|管理员（ADMIN）|InventoryDemoAdmin!2026|
|demo_staff|仓管员（STAFF）|InventoryDemoStaff!2026|
|demo_staff2|仓管员（STAFF）|InventoryDemoStaff2!2026|

## 验证

阶段七整理 30 条测试用例，后端 clean verify 共 22 项通过。前端锁定依赖安装和生产构建通过，Edge 生产预览复核九个页面及 32 项接口。正式 3306 演示库仅用于登录和查询。详见 [最终测试报告](docs/08-软件测试.md) 与 [质量和优化总结](docs/12-系统测试与优化总结.md)。

后端执行 `.\mvnw.cmd clean verify` 默认运行 bootstrap 测试。启用 `INVENTORY_MYSQL_TEST=true` 可运行 3 项 MySQL 只读测试。18 项 HTTP 与数据库权限测试使用独立 MySQL 实例，将初始化与授权脚本的库名替换为同一个 `inventory_stage4_` 前缀测试库。配置独立的非 3306 端口、测试应用账号、数据目录，设置 `INVENTORY_WRITE_TEST=true` 和 `INVENTORY_TEST_DATADIR`。隔离管理员凭据通过本地 `INVENTORY_TEST_ADMIN_PASSWORD` 提供。测试会核验实际库名、端口与数据目录。

## 文档

|文档|文档|
|---|---|
|[可行性分析](docs/01-可行性分析.md)|[开发计划](docs/02-项目开发计划.md)|
|[系统需求与权限](docs/03-需求分析.md)|[概要设计](docs/04-概要设计.md)|
|[详细设计与库存事务](docs/05-详细设计.md)|[数据库表与数据字典](docs/06-数据库设计.md)|
|[接口规范](docs/07-接口文档.md)|[测试计划与实测](docs/08-软件测试.md)|
|[DataGrip 使用说明](docs/09-DataGrip使用说明.md)|[开发日志](docs/10-项目开发日志.md)|
|[前端核心代码阅读指南](docs/前端核心代码阅读指南.md)|[后端核心代码阅读指南](docs/后端核心代码阅读指南.md)|
|[32 项前端接口核对表](docs/前端接口对接核对表.md)|[设计图索引](docs/diagrams/README.md)|
|[真实浏览器截图](docs/screenshots/README.md)| |
|[正式联调与验收报告](docs/11-系统联调与验收.md)|[用户使用手册](docs/用户使用手册.md)|
|[系统测试与优化总结](docs/12-系统测试与优化总结.md)| |
