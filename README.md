# 商品库存管理系统

本项目已完成阶段一工程初始化与阶段二需求、设计。当前可运行的功能是 Vue 欢迎页和 Spring Boot 健康接口。单仓库商品、分类、供应商、出入库、库存预警和历史、用户权限及 ECharts 首页统计属于后续业务开发范围。设计采用 ADMIN / STAFF 双角色、每笔一种商品、提交即记账；库存与流水同事务。

## 架构与技术栈

浏览器 → Vue 3.5.47 / Element Plus / Vue Router / ECharts → Axios / Vite 8.4.1 → Spring Boot 3.5.16（内置 Tomcat）→ 原生 MyBatis Starter 3.0.5 → MySQL 8.0.45。IDEA 打开项目根目录并导入 backend/pom.xml，Project SDK 选已有 JDK 21.0.10，编译目标 17，Maven 选 Wrapper 3.9.11。前端使用 Node 22.22.2 与 npm 10.9.7；DataGrip 管理 MySQL。

|路径|用途|
|---|---|
|frontend/|Vue 工程、锁文件、Vite 开发代理|
|backend/|Spring Boot 工程、Maven Wrapper、bootstrap 健康检查|
|sql/|数据库辅助检查，阶段三补充建库及数据脚本|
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

## 启动
后端终端进入 backend：`./mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=bootstrap`（PowerShell 建议将 -D 参数整体加引号）。
前端终端进入 frontend：`npm ci`，`npm run dev`。
页面 http://localhost:5173；后端 http://localhost:8080/api/health。
bootstrap 显式排除数据源自动配置，仅验证 HTTP，不表示数据库成功。正常数据库模式需要设置进程环境变量 DB_URL、DB_USERNAME、DB_PASSWORD，或使用被忽略的 backend/application-local.properties。禁止提交真实密码。
## 验证
backend：`./mvnw.cmd clean verify`。frontend：`npm run build`。提交 package-lock.json；后续安装使用 npm ci。
默认可执行 JAR 与内置 Tomcat；后续可按需求适配 WAR 和 SpringBootServletInitializer，不安装独立 Tomcat。
## 数据库安全检查
在本机终端执行 sql/check-database.ps1，MySQL 客户端通过 -p 安全提示输入密码；不会写入仓库。建库探针需有权限且成功后立即删除该空探针库，不影响业务数据库。

## 本机环境与注意事项
使用 JDK 21.0.10，编译 release 17。不安装额外 JDK 或 IDE。IDEA 已检测到相关插件文件，但 Ultimate 模块在现有配置中禁用，前端可使用内置终端。
Maven Wrapper 3.9.11，项目级 .mvn/settings.xml 只使用 HTTPS Maven Central，避免传递 POM 的快照/里程碑仓库造成延迟；不覆盖用户和全局 Maven 配置。
执行 npm ci 前先停止本项目 Vite，Windows 下运行中的原生模块可能造成 EPERM。前端全量使用 Element Plus，当前生产构建有包体积提示，后续页面开发时再按需优化。
Git 身份仅本地配置为 Zion-sjh / 1538933804@qq.com。本阶段不上传 GitHub。

## 阶段一实际结果
后端 verify 成功，JUnit 1/1通过，Java17字节码；前端 install、ci、build成功，浏览器代理请求及失败恢复验证通过。详见 docs/10-项目开发日志.md。
可执行包启动：进入 backend，运行 `java -jar target/inventory-backend-0.1.0.jar --spring.profiles.active=bootstrap`。
数据库登录及建库权限未验证；IDEA交互式项目导入仍需本机界面确认。阶段一无业务功能。
