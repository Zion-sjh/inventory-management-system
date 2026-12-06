
# 系统实测截图

`01-welcome.png` 是阶段一欢迎页验收记录。下表为阶段五 Edge 的真实运行截图，使用隔离 MySQL 的课程演示数据和测试商品。以 1366×768 浏览器视口采集，需要时延伸截图保留整张表或页面。

|截图|画面|
|---|---|
|[05-01](05-01-login.png)|登录，表单未填|
|[05-02](05-02-admin-dashboard.png)|管理员总览，含五项指标、趋势及分类图|
|[05-03](05-03-products.png)|商品管理|
|[05-04](05-04-categories.png)|商品分类|
|[05-05](05-05-suppliers.png)|供应商管理|
|[05-06](05-06-stock-in.png)|入库和真实记账流水|
|[05-07](05-07-stock-out.png)|出库和真实记账流水|
|[05-08](05-08-inventory-warning.png)|库存预警，验收商品为低库存|
|[05-09](05-09-users.png)|管理员的用户管理|
|[05-10](05-10-staff.png)|仓管员查询商品|
|[05-11](05-11-insufficient-stock.png)|库存不足拒绝出库，余量 5|
|[05-12](05-12-out-of-stock.png)|剩余 5 件出库后，查询到缺货|

阶段二的设计图和界面原型在 [diagrams](../diagrams/README.md)。

## 阶段六截图复核

阶段六在两个桌面视口重新运行九个页面。页面实现沿用阶段五，现有 12 张 Edge 实拍仍对应当前界面，保留作为验收截图。联调新增的库存与接口证据见 [系统联调与验收报告](../11-系统联调与验收.md)。

DataGrip 六表结构截图待人工补充。打开已验证的 3306 数据源，展开 inventory_management → Tables，显示六张核心表后截图。实际库结构与七条外键已通过 MySQL 查询核验。

## 阶段七交付证据

原 12 张业务截图保留。下列五张页面截图由 Edge 对真实生产预览和隔离数据拍摄，四张命令截图由 Edge 打开实际运行输出节选后拍摄。命令截图只保留公开启动状态、产物大小和测试数量。

|截图|内容|
|---|---|
|[07-02](07-02-admin-dashboard.png)|最终首页、真实统计与 ECharts|
|[07-06](07-06-stock-in.png)|入库成功和原流水|
|[07-07](07-07-stock-out.png)|出库后库存更新|
|[07-11](07-11-insufficient-stock.png)|余额 5 时拒绝出库 10|
|[07-12](07-12-out-of-stock.png)|最终缺货状态|
|[07-13](07-13-backend-startup.png)|Spring Boot 正常模式启动输出|
|[07-14](07-14-vue-dev.png)|Vite 开发服务启动输出|
|[07-15](07-15-maven-verify.png)|Maven 最终 22 项回归输出|
|[07-16](07-16-vite-build.png)|Vite 最终生产构建输出|

需人工补充两张截图。IDEA 打开整个项目后，展开 `frontend`、`backend`、`sql`、`docs`。DataGrip 在项目数据源展开 `inventory_management` 的六张表。
