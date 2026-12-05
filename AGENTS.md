# 商品库存管理系统开发规范

## 项目与环境

项目目录名 inventory-management-system，数据库 inventory_management。按指导书完成两周、3～4人的本科软件工程课程设计。每阶段先阅读本文件、README、已有源码、设计文档和 Git 状态，再按已授权阶段实施。成员、日期、贡献与测试结果据实记录。

- IDEA 2026.1.2 统一开发前端和后端，DataGrip 管理 MySQL。既有启动配置及全局环境保留。
- JDK 21.0.10、Java release 17、Maven Wrapper 3.9.11、Node.js 22.22.2、npm 10.9.7、MySQL 8.0.45、Git 2.53.0。
- Vue 3.5.47、Vite 8.4.1、plugin-vue 6.1.1、Element Plus 2.14.9、Axios 1.22.0、Vue Router 4.6.4、ECharts 6.1.0。依赖以锁文件为准。
- Spring Boot 3.5.16、原生 MyBatis Starter 3.0.5、Spring MVC、Validation、事务管理、MySQL Connector/J、内置 Tomcat 和 JUnit。传递依赖由 Boot BOM 管理。Spring Security 已按详细设计接入，版本由 Boot BOM 管理。
- 前后端分离，Vite 5173 将 /api 转发至 Spring Boot 8080，MySQL 3306。保持单体，禁止 Node.js 后端、SQLite、MyBatis-Plus 和 JPA 替代指定组件。保留已有 IDE 和工具，不增装非必要软件。

## 业务与权限

单仓库、简体中文，单商品出入库，提交即记账，无审批或单据明细表。核心功能为登录与退出、真实数据首页统计、商品及分类和供应商、入库、出库、库存查询及预警、历史、用户管理。

|权限|ADMIN|STAFF|
|---|---|---|
|登录、退出、身份查询、首页|允许|允许|
|商品、分类、供应商、库存、预警、历史查询|允许|允许|
|登记入库、出库|允许|允许|
|商品维护、分类维护及无关联删除、供应商维护|允许|禁止|
|用户查询与维护、角色分配、启停及密码重置|允许|禁止|

菜单按角色呈现，后端以会话、CSRF、账号状态、当前角色独立授权。密码 BCrypt 哈希，不出现在响应中。保留至少一个启用管理员。

## 数据和接口

- 仅六张核心表：sys_user、category、supplier、product、stock_in、stock_out。InnoDB、utf8mb4，主外键限制、金额 DECIMAL、参数化 SQL。商品与用户启停保留历史，供应商只启停，分类有商品关联不得删除，流水只追加。
- 商品创建库存为 0，编辑接口不接收 stock。数量为正整数，库存不得为负。出库以商品状态和库存为条件原子扣减，检查影响行数；库存与记录同一 Service 事务，失败回滚。本次提交 UUID 生成唯一流水编号，重复不记账。
- 0 为 OUT_OF_STOCK，0<库存≤预警值为 LOW，高于预警值为 NORMAL；预警清单只含启用商品。ECharts 使用真实 SQL 聚合口径。
- Controller、Service、Mapper、Entity、DTO/VO、Config 分层。按 [接口契约](docs/07-接口文档.md) 使用 /api、HTTP 状态、JSON、分页与响应白名单，变更同步校订需求、设计、数据字典和测试。现有 /api/health 保留原格式；默认模式实际查询 MySQL，bootstrap 仅验证 HTTP。
- 使用中文表单校验、加载/空态/错误反馈及启停确认。保密凭据通过本地配置或环境变量，Git 仅提交相关文件，不含缓存、构建产物及凭据。

## 测试与开发顺序

先静态检查需求、权限、字段、SQL、事务和契约，再用 JUnit、真 MySQL 集成和浏览器测试。覆盖库存不足、非法数量、重复提交、流水写入失败回滚和并发超扣。未执行则标明待测试。

阶段一初始化 → 阶段二需求与设计 → 阶段三先用 DataGrip 验证 MySQL 登录与建库权限，再落实六表、种子数据及正常数据源集成验证 → 登录与用户及基础资料 → 商品和库存业务 → 首页与联调 → 集成测试和验收 → 按授权上传 GitHub、整理课程报告。正常模式通过 DB_HOST、DB_PORT、DB_NAME、DB_USERNAME、DB_PASSWORD 配置专用账号，启动时实际查询 MySQL。独立诊断保留 bootstrap。现有 3306 服务的管理登录与项目库初始化结果以开发日志为准。后续以本文件及 docs/01 至 docs/08 为依据。

每阶段更新 [开发日志](docs/10-项目开发日志.md)，按指导书记录实际进度、偏差与调整。阶段九整理组报告、每人至少800字总结、参考文献和测试材料。

[DataGrip 使用说明](docs/09-DataGrip使用说明.md) 与 [SQL 初始化](sql/init.sql) 是项目级数据库操作依据。先检查现有库，演示初始化仅在空表时写入，应用权限由管理连接按表分配。数据库约束负责 PK、FK、唯一性和数值边界，库存记账与状态校验由后续事务 Service 实现。

阶段四已完成 32 项后端接口。Vue 联调先取 CSRF，登录后刷新令牌，写操作携带会话及令牌。写操作集成测试必须使用 inventory_stage4_ 前缀的隔离库与匹配的数据目录，禁止连接正式演示库。
