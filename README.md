# 商品库存管理系统
阶段一初始化，尚未实现库存业务。IDEA 打开本根目录，将 backend/pom.xml 导入 Maven；Project SDK 选现有 JDK 21，语言/编译目标17，Maven 选 Wrapper。前端在 IDEA 终端执行 npm 命令。DataGrip 管理 MySQL。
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
