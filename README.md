# 商品库存管理系统

本项目是本科《软件工程》课程设计，面向中小商家的单仓库库存管理。采用前后端分离架构，已实现 9 个 Vue 页面和 32 个业务及认证接口，包含设计图、数据库初始化脚本、测试报告和用户手册。

## 主要功能

|功能|使用方式|
|---|---|
|登录与权限|管理员（ADMIN）维护主数据和账号，仓管员（STAFF）查询资料、登记出入库|
|数据总览|显示商品种类、库存总量、当日出入库和预警数量，并用 ECharts 展示七日趋势及分类占比|
|商品、分类与供应商|按名称或编号查询、分页、维护和启停，有历史关联的数据受保护|
|入库与出库|每笔登记一种商品，校验数量及余额后立即记账，保留原流水|
|库存与历史|实时查询正常、库存不足及缺货状态，按商品、日期或类型查看流水|
|用户管理|管理员维护用户、角色、启停和密码，系统保护最后一个启用管理员|

库存与流水在同一事务中写入，出库由数据库按库存条件原子扣减。网络重试沿用原业务 UUID，避免重复记账。首页和预警读取真实 MySQL 数据。

## 技术栈与架构

|类别|组件与版本|
|---|---|
|开发工具|IntelliJ IDEA 2026.1.2|
|数据库管理|DataGrip|
|前端运行与依赖|Node.js 22.22.2、npm 10.9.7|
|前端构建|Vite 8.4.1、@vitejs/plugin-vue 6.1.1|
|前端框架与组件|Vue 3.5.47、Element Plus 2.14.9、Vue Router 4.6.4|
|请求与可视化|Axios 1.22.0、ECharts 6.1.0|
|后端开发|Java，JDK 21.0.10，编译目标 Java 17，Maven Wrapper 3.9.11|
|后端框架|Spring Boot 3.5.16、内置 Tomcat、Spring Security|
|数据库访问|原生 MyBatis Starter 3.0.5、MySQL Connector/J|
|关系数据库|MySQL 8.0.45|
|源码管理|Git、GitHub|

浏览器 → Vue / Axios → Spring Boot → 原生 MyBatis → MySQL。开发时，Vite 将同源 `/api` 请求代理到后端。

![系统总体架构图](docs/diagrams/05-architecture.svg)

## 项目目录

|路径|用途|
|---|---|
|[frontend](frontend)|Vue 页面、公共组件、客户端请求、依赖锁和 Vite 配置|
|[backend](backend)|Spring Boot、MyBatis Mapper、Maven Wrapper 和 JUnit 测试|
|[sql](sql)|建库建表、种子数据、应用账户授权和只读验收|
|[docs](docs)|软件工程文档、测试与交付报告|
|[docs/diagrams](docs/diagrams)|14 张软件工程设计图及 DOT 源文件|
|[docs/screenshots](docs/screenshots)|实际运行截图和构建证据|
|[start-system.cmd](start-system.cmd)|Windows 便捷启动入口|
|[AGENTS.md](AGENTS.md)|项目开发和验收规范|

## 系统运行效果

![管理员数据总览](docs/screenshots/07-02-admin-dashboard.png)

<details>
<summary>查看登录、商品、出入库与库存预警页面</summary>

![登录](docs/screenshots/05-01-login.png)

![商品管理](docs/screenshots/05-03-products.png)

![入库](docs/screenshots/07-06-stock-in.png)

![出库](docs/screenshots/07-07-stock-out.png)

![库存预警](docs/screenshots/05-08-inventory-warning.png)

</details>

## 从 GitHub 获取源码

仓库为私有。接受协作者邀请后，使用获授权的 GitHub 账号打开仓库，可在 **Code → Download ZIP** 下载源码，或运行下列命令获取源码与完整 Git 历史。

```powershell
git clone https://github.com/Zion-sjh/inventory-management-system.git
cd inventory-management-system
```

下方命令的相对目录均从解压后的项目根目录开始。使用上表的 JDK、Node.js 与 MySQL 版本可复现验收环境。首次运行需要网络下载 Maven Wrapper 和项目依赖。

### 在 IDEA 打开

1. 使用 **File → Open** 选择整个 `inventory-management-system` 文件夹。通过 Maven 工具窗口添加 [backend/pom.xml](backend/pom.xml)。
2. 在 **File → Project Structure → Project** 选择已安装的 JDK 21。后端 `pom.xml` 固定 Java 17 编译目标。Maven 设置选择项目的 Maven Wrapper。
3. 在 IDEA Terminal 运行 `java -version`、`node -v` 和 `npm.cmd -v` 检查运行环境。需要通过主类运行时，选择 `com.course.inventory.InventoryApplication`，模块选 backend，工作目录设为项目下的 `backend`。

### 初始化 MySQL

1. 启动本地 MySQL。在 DataGrip 创建到 `localhost:3306` 的管理数据源，使用自己有建库和授权权限的账号。常见 Windows 服务名为 MySQL80，可以用 `Get-Service MySQL80` 检查状态。
2. 在新库场景，用管理数据源运行 [sql/init.sql](sql/init.sql)。脚本创建 `inventory_management`、六张业务表与演示数据。刷新 Schemas 并勾选项目库，再运行 [sql/03-verify.sql](sql/03-verify.sql) 核对。已有数据库时先确认库的来源与结构。 [DataGrip 详细步骤](docs/09-DataGrip使用说明.md)
3. 若项目应用账号尚不存在，在 DataGrip 的管理控制台运行下列语句，安全保存 MySQL 返回的随机密码。随后运行 [sql/04-app-grants.sql](sql/04-app-grants.sql) 分配项目表权限。

   ```sql
   CREATE USER 'inventory_app'@'127.0.0.1' IDENTIFIED BY RANDOM PASSWORD;
   ```

4. 从项目根目录执行 `Copy-Item backend/application-local.properties.example backend/application-local.properties`。在本机编辑该文件，取消 `DB_PASSWORD` 行的注释并填写应用账号密码。改用其他端口、库或账号时同步修改对应配置。实际配置文件由 Git 忽略。网页登录账号由初始化脚本导入，与 MySQL 管理账号和应用账号分别使用。

### 启动并登录

在第一个从项目根目录打开的终端启动后端。

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

在第二个从项目根目录打开的终端安装并启动前端。

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

浏览器打开 [商品库存管理系统](http://localhost:5173)。[后端健康检查](http://localhost:8080/api/health)应返回 `UP` 和“MySQL 已连接”。`localhost` 指运行项目的当前电脑，GitHub 仓库提供源代码下载。

|初始化后的演示账号|角色|公开演示密码|
|---|---|---|
|demo_admin|管理员（ADMIN）|InventoryDemoAdmin!2026|
|demo_staff|仓管员（STAFF）|InventoryDemoStaff!2026|
|demo_staff2|仓管员（STAFF）|InventoryDemoStaff2!2026|

这些账号和密码用于本地课程演示，种子脚本存储 BCrypt 哈希。使用管理员登录后可创建自己的系统账号。

### Windows 便捷启动与关闭

MySQL80 已运行、本地数据库配置已填写、前端依赖已安装且 8080、5173 空闲时，可在项目根目录运行 `.\start-system.cmd`。脚本会从自身位置定位项目，先启动后端并等待健康检查，再启动前端。按各自运行终端的 **Ctrl+C** 关闭，若 Windows 提示确认结束批处理，输入 Y。MySQL 服务继续运行。MySQL 服务名称不同的设备可使用上面的两个终端命令。

## 测试与构建

在 Windows 11、Edge 和隔离 MySQL 验证了 **9 个页面、32 个业务及认证接口、30 条软件测试用例和 22 项后端自动化测试**。正式演示库对账差异和孤立外键记录均为 0。前端生产构建通过，入口 CSS 从 367.64 kB 降至 153.62 kB，两处 Vite 分块体积提示消除。5 并发、1,000 种商品和 10,072 笔记录的隔离样本整体 P95 为 731.4 ms。

在 `frontend` 运行 `npm.cmd run build` 生成 `dist`，在 `backend` 运行 `.\mvnw.cmd clean verify` 默认执行 bootstrap 测试。完整 22 项包含真 MySQL 用例，运行前需准备独立 MySQL 实例、非 3306 端口和 `inventory_stage4_` 前缀测试库，再设置 `INVENTORY_MYSQL_TEST=true`、`INVENTORY_WRITE_TEST=true` 与 `INVENTORY_TEST_DATADIR`。使用独立实例的 DB_HOST、DB_PORT、DB_NAME、DB_USERNAME、DB_PASSWORD 配置测试应用账号。隔离管理员密码可从 `INVENTORY_TEST_ADMIN_PASSWORD` 本机提供。测试条件与观察结果见[最终测试报告](docs/08-软件测试.md)及[质量与优化总结](docs/12-系统测试与优化总结.md)。

## 文档索引

|文档|文档|
|---|---|
|[可行性分析](docs/01-可行性分析.md)|[项目开发计划](docs/02-项目开发计划.md)|
|[系统需求与权限](docs/03-需求分析.md)|[概要设计](docs/04-概要设计.md)|
|[详细设计与库存事务](docs/05-详细设计.md)|[数据库设计与数据字典](docs/06-数据库设计.md)|
|[接口规范](docs/07-接口文档.md)|[最终软件测试报告](docs/08-软件测试.md)|
|[DataGrip 使用说明](docs/09-DataGrip使用说明.md)|[开发日志](docs/10-项目开发日志.md)|
|[正式联调与验收报告](docs/11-系统联调与验收.md)|[测试与优化总结](docs/12-系统测试与优化总结.md)|
|[GitHub 交付说明](docs/13-GitHub交付说明.md)|[用户使用手册](docs/用户使用手册.md)|
|[前端核心代码阅读指南](docs/前端核心代码阅读指南.md)|[后端核心代码阅读指南](docs/后端核心代码阅读指南.md)|
|[32 项前端接口核对表](docs/前端接口对接核对表.md)|[设计图索引](docs/diagrams/README.md)|
|[真实运行截图索引](docs/screenshots/README.md)| |
