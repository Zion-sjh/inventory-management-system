# 13-GitHub 交付说明

|项|实测结果|
|---|---|
|仓库|[Zion-sjh/inventory-management-system](https://github.com/Zion-sjh/inventory-management-system)|
|所有者与可见性|Zion-sjh，私有|
|默认分支|main|
|首次上传日期|2026-12-06|
|首个交付提交|`cb6a79424d4ca0616db4ec8b13a30a400cd345c9`|
|源码验收基线|`e6be757`|
|Topics|vue3、spring-boot、mybatis、mysql、inventory-management、software-engineering、course-project|

## 远程内容和安全复核

保留阶段一至七的 17 个既有提交。首个交付提交上传后，通过 GitHub 授权接口比对 main 的 Git 树与提交链。203 个跟踪文件以及首次推送时的 18 个提交均与本地一致。仓库包含 Vue 和 Spring Boot 源码、SQL、Wrapper、npm 锁文件、测试、设计文档、14 组 DOT/SVG、22 张截图及 Windows 启动脚本。

GitHub 渲染的 README 已实际读取。架构图及六张运行截图均出现在渲染结果中，每张图片从 GitHub 读取后均与本地对应文件逐字节一致。

上传前对待交付文件和完整 Git 历史进行了本地真实凭据比对、常见令牌与私钥标记扫描、敏感文件名检查和大文件检查，并复核了 22 张截图。扫描结果未发现凭据匹配、私有数据库配置、登录文件、依赖缓存或软件安装包。演示账号为种子脚本的公开测试账号。仓库的实际可见性已通过 GitHub 接口核验。

## 重新克隆与构建

从上方 GitHub 私有仓库 HTTPS 地址克隆到独立的 Windows 临时目录。初次克隆的 HEAD 与首个交付提交一致，目录名称包含空格。使用新建的 Maven Wrapper 目录、Maven 本地仓库和 npm 缓存，以已安装的 JDK 21.0.10、Node.js 22.22.2 与 npm 10.9.7 执行验证。

|项目|观察结果|
|---|---|
|Wrapper|克隆中直接运行 `mvnw.cmd -version` 得到 Apache Maven 3.9.11|
|后端|空 Maven 依赖仓库中执行 `clean verify`，22 项通过，0 失败、0 错误、0 跳过，完成 Spring Boot 可执行 JAR 打包|
|前端|克隆中使用空 npm 缓存完成 `npm ci`，88 个包安装成功。实际执行 `npm run build`，Vite 生产构建通过|
|SQL|从克隆执行原样 `init.sql` 和授权脚本，在独立 33311 实例初始化模型和演示账套。六张表、七条外键，库存及孤立外键差异为 0|
|Windows 启动脚本|从克隆目录之外运行 `start-system.cmd`，脚本定位到同目录下的 PowerShell 脚本，正确检测本机已占用的 8080 并提示对应 PID|
|配置样例|真实连接信息通过本次测试的临时进程配置提供。GitHub 中保留可复制的本地配置样例|

## 克隆运行复验

克隆内使用 `mvnw.cmd spring-boot:run` 与 `npm.cmd run dev` 实际启动。后端 18088 正常连接独立 MySQL 33311，前端 15188 的代理健康检查返回 HTTP 200 和“MySQL 已连接”。Edge 登录了 ADMIN 与 STAFF，实际访问了九个页面并验证查询接口、首页图表、仓管员管理权限拒绝（HTTP 403）及路由限制。浏览器以登录和读取为主，写操作、事务和并发覆盖由独立测试库的 22 项回归承担。

正式演示库 3306 的只读验收快照 SHA-256 前后一致，库存差异与孤立外键记录均为 0。已将复验记录作为文档更新补充到同一个 main 分支，应用源码、SQL 和启动脚本沿用实际构建与运行的版本。阶段八交付验证完成。

## 老师查看与下载

1. 仓库所有者登录 GitHub，在目标仓库中选择 **Settings → Collaborators → Add people**，输入老师的 GitHub 用户名并发送邀请。
2. 老师用该账号接受邀请后，可以在仓库首页查看 README、设计图和报告，通过 **Code → Download ZIP** 下载源码，或复制 HTTPS 地址执行 `git clone` 获取完整历史。 [GitHub 私有仓库协作者邀请说明](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/repository-access-and-collaboration/inviting-collaborators-to-a-personal-repository)

启动步骤见 [README](../README.md)，业务操作见 [用户使用手册](用户使用手册.md)。[截图索引](screenshots/README.md)已注明两张需人工补充的截图：IDEA 打开完整项目后的目录，以及 DataGrip 展开项目六张表后的数据库结构。
