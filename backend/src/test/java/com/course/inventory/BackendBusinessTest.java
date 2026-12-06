package com.course.inventory;

import com.course.inventory.common.Queries;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import static com.course.inventory.ApiTestClient.credentials;
import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "INVENTORY_WRITE_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BackendBusinessTest {

    private static final String ADMIN_PASSWORD = "InventoryDemoAdmin!2026";
    private static final String STAFF_PASSWORD = "InventoryDemoStaff!2026";
    private static final String NEW_PASSWORD = "InventoryTestUser!2026";

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;

    @BeforeAll
    void verifyIsolation() {
        String schema = System.getenv("DB_NAME");
        String host = System.getenv("DB_HOST");
        String dbPort = System.getenv("DB_PORT");
        assertThat(schema).matches("inventory_stage4(?:_[a-z0-9]+)+");
        assertThat(host).isIn("127.0.0.1", "localhost");
        assertThat(dbPort).matches("[0-9]{4,5}").isNotEqualTo("3306");
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo(schema);
        assertThat(jdbc.queryForObject("SELECT @@port", Integer.class)).isEqualTo(Integer.valueOf(dbPort));
        String dataDir = jdbc.queryForObject("SELECT @@datadir", String.class);
        assertThat(java.nio.file.Path.of(dataDir).normalize()).isEqualTo(
            java.nio.file.Path.of(System.getenv("INVENTORY_TEST_DATADIR")).normalize());
    }

    @Test
    void authenticationCsrfSessionRotationAndLogout() throws Exception {
        var client = new ApiTestClient(port);
        client.get("/auth/me").error(401, "UNAUTHENTICATED");
        client.get("/products").error(401, "UNAUTHENTICATED");
        client.request("POST", "/auth/login", credentials("demo_admin", ADMIN_PASSWORD), false).error(403, "CSRF_INVALID");
        String firstToken = client.csrf();
        String firstSession = client.sessionId();
        client.send("POST", "/auth/login", credentials("demo_admin", "WrongPassword-123")).error(401, "INVALID_CREDENTIALS");
        client.send("POST", "/auth/login", credentials("nonexistent_user", ADMIN_PASSWORD)).error(401, "INVALID_CREDENTIALS");
        var login = client.send("POST", "/auth/login", credentials("DEMO_ADMIN", ADMIN_PASSWORD)).expect(200);
        assertThat(login.path("role").asText()).isEqualTo("ADMIN");
        assertThat(login.has("password")).isFalse();
        assertThat(client.sessionId()).isNotEqualTo(firstSession);
        assertThat(client.csrf()).isNotEqualTo(firstToken);
        assertThat(client.get("/auth/me").expect(200).path("id").isTextual()).isTrue();
        client.request("POST", "/auth/logout", null, false).error(403, "CSRF_INVALID");
        client.send("POST", "/auth/logout", null).expect(200);
        client.get("/auth/me").error(401, "UNAUTHENTICATED");
    }

    @Test
    void staffCanReadAndCannotChangeMasterDataOrUsers() throws Exception {
        var clerk = staff();
        assertThat(clerk.get("/auth/me").expect(200).path("role").asText()).isEqualTo("STAFF");
        clerk.get("/products").expect(200);
        clerk.get("/categories").expect(200);
        clerk.get("/suppliers").expect(200);
        clerk.get("/inventory").expect(200);
        clerk.get("/stock-in").expect(200);
        clerk.get("/stock-out").expect(200);
        clerk.get("/dashboard/summary").expect(200);
        clerk.get("/users").error(403, "FORBIDDEN");
        for (String path : new String[]{"/categories", "/suppliers", "/products", "/users"}) {
            clerk.send("POST", path, Map.of()).error(403, "FORBIDDEN");
        }
        clerk.send("PUT", "/users/2", Map.of("realName", "无权", "role", "ADMIN")).error(403, "FORBIDDEN");
        clerk.send("PATCH", "/products/1/status", Map.of("status", 0)).error(403, "FORBIDDEN");
        clerk.request("POST", "/stock-in", in("1", "1", 3, uuid()), false).error(403, "CSRF_INVALID");
    }

    @Test
    void adminUserLifecycleAndLivePermissionRefresh() throws Exception {
        var admin = admin();
        var name = "test_" + suffix();
        var created = admin.send("POST", "/users", newUser(name, "ADMIN")).expect(201);
        String id = created.path("id").asText();
        assertThat(created.has("password")).isFalse();
        assertThat(admin.get("/users?keyword=" + name + "&role=ADMIN&status=1&pageSize=1")
            .expect(200).path("total").asLong()).isEqualTo(1);
        var owner = new ApiTestClient(port);
        owner.login(name, NEW_PASSWORD);
        admin.send("PUT", "/users/" + id, Map.of("realName", "改名", "role", "STAFF")).expect(200);
        owner.get("/users").error(403, "FORBIDDEN");
        assertThat(owner.get("/auth/me").expect(200).path("role").asText()).isEqualTo("STAFF");
        admin.send("PATCH", "/users/" + id + "/status", Map.of("status", 0)).expect(200);
        owner.get("/auth/me").error(401, "UNAUTHENTICATED");
        owner.csrf();
        owner.send("POST", "/auth/login", credentials(name, NEW_PASSWORD)).error(401, "INVALID_CREDENTIALS");
        admin.send("PATCH", "/users/" + id + "/status", Map.of("status", 1)).expect(200);
        owner.login(name, NEW_PASSWORD);
        var reset = NEW_PASSWORD + "reset";
        admin.send("PUT", "/users/" + id + "/password", Map.of("password", reset)).expect(200);
        owner.get("/auth/me").error(401, "UNAUTHENTICATED");
        owner.login(name, reset);
        admin.send("POST", "/users", newUser(name, "STAFF")).error(409, "DUPLICATE_KEY");
        admin.send("PUT", "/users/" + id, Map.of("realName", "改名", "role", "SUPER")).error(400, "VALIDATION_ERROR");
    }

    @Test
    void lastEnabledAdministratorCannotBeDisabledOrDemoted() throws Exception {
        var admin = admin();
        String id = admin.get("/auth/me").expect(200).path("id").asText();
        admin.send("PATCH", "/users/" + id + "/status", Map.of("status", 0)).error(409, "LAST_ADMIN");
        admin.send("PUT", "/users/" + id, Map.of("realName", "保留", "role", "STAFF")).error(409, "LAST_ADMIN");
    }

    @Test
    void categoryAndSupplierMaintenance() throws Exception {
        var admin = admin();
        String name = "测试分类" + suffix();
        var category = admin.send("POST", "/categories", Map.of("name", name, "description", " ")).expect(201);
        assertThat(category.path("description").isNull()).isTrue();
        String cid = category.path("id").asText();
        assertThat(admin.get("/categories?keyword=" + enc(name) + "&status=1").expect(200).path("total").asInt()).isEqualTo(1);
        admin.send("POST", "/categories", Map.of("name", name)).error(409, "DUPLICATE_KEY");
        admin.send("POST", "/categories", Map.of("name", " ")).error(400, "VALIDATION_ERROR");
        admin.send("PUT", "/categories/" + cid, Map.of("name", name, "status", 0)).expect(200);
        admin.send("DELETE", "/categories/" + cid, null).expect(200);
        admin.send("DELETE", "/categories/" + cid, null).error(404, "NOT_FOUND");
        admin.send("DELETE", "/categories/1", null).error(409, "RELATED_DATA");

        String company = "测试供应商" + suffix();
        var supplier = admin.send("POST", "/suppliers", Map.of("name", company, "phone", "010-00001111")).expect(201);
        String sid = supplier.path("id").asText();
        assertThat(admin.get("/suppliers?keyword=" + enc(company)).expect(200).path("items").get(0).path("phone").asText())
            .isEqualTo("010-00001111");
        admin.send("PUT", "/suppliers/" + sid, Map.of("name", company, "contactPerson", "联系人", "address", "示例街"))
            .expect(200);
        var clerk = staff();
        var productForm = new LinkedHashMap<>(productBody("TEST-" + suffix(), 10));
        productForm.put("supplierId", sid);
        String pid = admin.send("POST", "/products", productForm).expect(201).path("id").asText();
        clerk.send("POST", "/stock-in", in(pid, sid, 1, uuid())).expect(201);
        admin.send("PATCH", "/suppliers/" + sid + "/status", Map.of("status", 0)).expect(200);
        clerk.send("POST", "/stock-in", in(pid, sid, 1, uuid())).error(409, "SUPPLIER_DISABLED");
        assertThat(clerk.get("/inventory/" + pid + "/history").expect(200).path("items").get(0)
            .path("supplierName").asText()).isEqualTo(company);
        assertLedger(pid, 1, 0, 1);
        admin.send("PUT", "/suppliers/" + sid, Map.of("name", company, "phone", "bad")).error(400, "VALIDATION_ERROR");
        admin.send("PATCH", "/suppliers/9223372036854775807/status", Map.of("status", 1)).error(404, "NOT_FOUND");
    }

    @Test
    void productValidationAndSearch() throws Exception {
        var admin = admin();
        String code = "TEST-" + suffix();
        var form = productBody(code, 10);
        var row = admin.send("POST", "/products", form).expect(201);
        String id = row.path("id").asText();
        assertThat(row.path("stock").asInt()).isZero();
        assertThat(row.path("purchasePrice").asText()).isEqualTo("3.50");
        assertThat(row.path("createdAt").asText()).endsWith("+08:00");
        var found = admin.get("/products?productCode=" + code + "&categoryId=1&status=1&pageSize=1").expect(200);
        assertThat(found.path("total").asInt()).isEqualTo(1);
        assertThat(found.path("items").get(0).path("id").asText()).isEqualTo(id);
        var later = admin.get("/products?productCode=" + code + "&page=2&pageSize=1").expect(200);
        assertThat(later.path("items").size()).isZero();
        assertThat(later.path("total").asInt()).isEqualTo(1);
        var changed = new LinkedHashMap<>(form);
        changed.put("name", "更新后的校验商品" + suffix());
        assertThat(admin.send("PUT", "/products/" + id, changed).expect(200).path("name").asText())
            .isEqualTo(changed.get("name"));
        assertThat(admin.get("/products?keyword=" + enc(changed.get("name").toString()))
            .expect(200).path("total").asInt()).isEqualTo(1);
        admin.send("POST", "/products", form).error(409, "DUPLICATE_KEY");
        changed.put("stock", 99);
        admin.send("PUT", "/products/" + id, changed).error(400, "VALIDATION_ERROR");
        changed.remove("stock");
        changed.put("categoryId", "9223372036854775807");
        admin.send("PUT", "/products/" + id, changed).error(409, "INVALID_ASSOCIATION");
        changed.put("categoryId", "1");
        changed.put("purchasePrice", "-1.00");
        admin.send("PUT", "/products/" + id, changed).error(400, "VALIDATION_ERROR");
        changed.put("purchasePrice", 3.5);
        admin.send("PUT", "/products/" + id, changed).error(400, "VALIDATION_ERROR");
        assertThat(admin.get("/products/" + id).expect(200).path("stock").asInt()).isZero();
        assertThat(admin.get("/products?keyword=" + enc("' OR 1=1 --")).expect(200).path("total").asInt()).isZero();
        assertThat(admin.get("/products?keyword=" + enc("%")).expect(200).path("total").asInt()).isZero();
        admin.get("/products?page=0").error(400, "VALIDATION_ERROR");
        admin.get("/products?pageSize=101").error(400, "VALIDATION_ERROR");
        admin.get("/products/9223372036854775807").error(404, "NOT_FOUND");
        admin.send("PATCH", "/products/" + id + "/status", Map.of("status", 0)).expect(200);
        var clerk = staff();
        clerk.send("POST", "/stock-out", out(id, 1, uuid())).error(409, "PRODUCT_DISABLED");
        clerk.send("POST", "/stock-in", in(id, "1", 1, uuid())).error(409, "PRODUCT_DISABLED");
        assertLedger(id, 0, 0, 0);
        admin.send("PATCH", "/products/" + id + "/status", Map.of("status", 1)).expect(200);
    }

    @Test
    void inventoryJourneyAndFilteredHistory() throws Exception {
        var admin = admin();
        var clerk = staff();
        String id = product(admin, 10);
        assertState(clerk, id, "OUT_OF_STOCK", 0);
        String incomingRequest = uuid();
        var received = clerk.send("POST", "/stock-in", in(id, "1", 100, incomingRequest)).expect(201);
        assertThat(received.path("currentStock").asInt()).isEqualTo(100);
        assertThat(received.path("operatorName").asText()).isNotBlank();
        assertState(clerk, id, "NORMAL", 100);
        assertThat(clerk.send("POST", "/stock-out", out(id, 30, uuid())).expect(201).path("currentStock").asInt())
            .isEqualTo(70);
        assertThat(clerk.send("POST", "/stock-out", out(id, 65, uuid())).expect(201).path("currentStock").asInt())
            .isEqualTo(5);
        assertState(clerk, id, "LOW", 5);
        var warnings = clerk.get("/inventory/warnings?stockStatus=LOW&keyword=" + enc(
            jdbc.queryForObject("SELECT name FROM product WHERE id=?", String.class, Long.parseLong(id))))
            .expect(200).path("items");
        assertThat(warnings.get(0).path("id").asText()).isEqualTo(id);
        assertThat(clerk.get("/dashboard/summary").expect(200).path("warningCount").asLong()).isEqualTo(
            queryLong("SELECT COUNT(*) FROM product WHERE status=1 AND stock<=warning_stock"));
        clerk.send("POST", "/stock-out", out(id, 10, uuid())).error(409, "INSUFFICIENT_STOCK");
        assertThat(stock(id)).isEqualTo(5);
        clerk.send("POST", "/stock-out", out(id, 5, uuid())).expect(201);
        assertState(clerk, id, "OUT_OF_STOCK", 0);
        String today = LocalDate.now(Queries.SHANGHAI).toString();
        String filter = "&from=" + today + "&to=" + today;
        var item = clerk.get("/stock-in?productId=" + id + "&recordNo=" + received.path("recordNo").asText() + filter)
            .expect(200).path("items").get(0);
        assertThat(item.path("supplierId").asText()).isEqualTo("1");
        assertThat(item.has("currentStock")).isFalse();
        assertThat(clerk.get("/stock-out?productId=" + id + filter).expect(200).path("total").asInt()).isEqualTo(3);
        var all = clerk.get("/inventory/" + id + "/history").expect(200);
        assertThat(all.path("total").asInt()).isEqualTo(4);
        var items = all.path("items");
        for (int i = 1; i < items.size(); i++) {
            assertThat(items.get(i - 1).path("createdAt").asText()).isGreaterThanOrEqualTo(items.get(i).path("createdAt").asText());
        }
        assertThat(clerk.get("/inventory/" + id + "/history?type=IN").expect(200).path("total").asInt()).isEqualTo(1);
        assertThat(clerk.get("/inventory/" + id + "/history?type=OUT").expect(200).path("total").asInt()).isEqualTo(3);
        String tomorrow = LocalDate.now(Queries.SHANGHAI).plusDays(1).toString();
        assertThat(clerk.get("/inventory/" + id + "/history?from=" + tomorrow).expect(200).path("total").asInt())
            .isZero();
        admin.send("PATCH", "/products/" + id + "/status", Map.of("status", 0)).expect(200);
        assertThat(clerk.get("/inventory/" + id + "/history").expect(200).path("total").asInt()).isEqualTo(4);
        clerk.get("/stock-out?from=2026-12-06&to=2026-12-05").error(400, "VALIDATION_ERROR");
        clerk.get("/inventory/9223372036854775807/history").error(404, "NOT_FOUND");
        assertLedger(id, 1, 3, 0);
    }

    @Test
    void rejectsIllegalQuantitiesUnknownProductAndOverflow() throws Exception {
        var admin = admin();
        var clerk = staff();
        String id = product(admin, 10);
        for (Object invalid : new Object[]{0, -1, 1.5, "2", 2147483648L}) {
            clerk.send("POST", "/stock-in", in(id, "1", invalid, uuid())).error(400, "VALIDATION_ERROR");
            clerk.send("POST", "/stock-out", out(id, invalid, uuid())).error(400, "VALIDATION_ERROR");
        }
        clerk.send("POST", "/stock-in", in("9223372036854775807", "1", 1, uuid())).error(404, "NOT_FOUND");
        clerk.send("POST", "/stock-out", out("9223372036854775807", 1, uuid())).error(404, "NOT_FOUND");
        clerk.send("POST", "/stock-in", in(id, "9223372036854775807", 1, uuid())).error(404, "NOT_FOUND");
        clerk.send("POST", "/stock-in", in(id, "1", 1, "not-a-v4-uuid")).error(400, "VALIDATION_ERROR");
        var extras = new LinkedHashMap<>(in(id, "1", 1, uuid()));
        extras.put("operatorId", "1");
        clerk.send("POST", "/stock-in", extras).error(400, "VALIDATION_ERROR");
        assertLedger(id, 0, 0, 0);
        clerk.send("POST", "/stock-in", in(id, "1", Integer.MAX_VALUE, uuid())).expect(201);
        clerk.send("POST", "/stock-in", in(id, "1", 1, uuid())).error(409, "STOCK_LIMIT");
        assertLedger(id, 1, 0, Integer.MAX_VALUE);
    }

    @Test
    void concurrentIndependentOrdersDoNotOversell() throws Exception {
        String id = product(admin(), 10);
        var left = staff();
        var right = staff();
        left.send("POST", "/stock-in", in(id, "1", 100, uuid())).expect(201);
        var replies = parallel(left, right, "/stock-out", out(id, 80, uuid()), out(id, 80, uuid()));
        assertThat(replies).extracting(ApiTestClient.Reply::status).containsExactlyInAnyOrder(201, 409);
        for (var reply : replies) if (reply.status() == 409) reply.error(409, "INSUFFICIENT_STOCK");
        assertLedger(id, 1, 1, 20);
    }

    @Test
    void duplicateInboundAndOutboundAreBookedOnce() throws Exception {
        String id = product(admin(), 10);
        var left = staff();
        var right = staff();
        var inbound = in(id, "1", 100, uuid());
        var incomingReplies = parallel(left, right, "/stock-in", inbound, inbound);
        assertThat(incomingReplies).extracting(ApiTestClient.Reply::status).containsExactlyInAnyOrder(201, 409);
        for (var reply : incomingReplies) if (reply.status() == 409) reply.error(409, "DUPLICATE_SUBMISSION");
        right.send("POST", "/stock-in", inbound).error(409, "DUPLICATE_SUBMISSION");
        String outRequest = uuid();
        var replies = parallel(left, right, "/stock-out", out(id, 80, outRequest), out(id, 80, outRequest));
        assertThat(replies).extracting(ApiTestClient.Reply::status).containsExactlyInAnyOrder(201, 409);
        for (var reply : replies) if (reply.status() == 409) reply.error(409, "DUPLICATE_SUBMISSION");
        right.send("POST", "/stock-out", out(id, 80, outRequest)).error(409, "DUPLICATE_SUBMISSION");
        assertLedger(id, 1, 1, 20);
        String inRecord = "IN-" + ((String) inbound.get("requestId")).replace("-", "");
        String outRecord = "OUT-" + outRequest.replace("-", "");
        assertThat(left.get("/stock-in?recordNo=" + inRecord).expect(200).path("total").asInt()).isEqualTo(1);
        assertThat(right.get("/stock-out?recordNo=" + outRecord).expect(200).path("total").asInt()).isEqualTo(1);
    }

@Test
    void sameRequestIdWithDifferentPayloadKeepsOriginalLedger() throws Exception {
        String id = product(admin(), 10);
        var clerk = staff();
        String receipt = uuid();
        String shipment = uuid();
        var acceptedIn = clerk.send("POST", "/stock-in", in(id, "1", 40, receipt)).expect(201);
        clerk.send("POST", "/stock-in", in(id, "1", 3, receipt)).error(409, "DUPLICATE_SUBMISSION");
        var acceptedOut = clerk.send("POST", "/stock-out", out(id, 8, shipment)).expect(201);
        clerk.send("POST", "/stock-out", out(id, 2, shipment)).error(409, "DUPLICATE_SUBMISSION");

        assertThat(clerk.get("/stock-in?recordNo=" + acceptedIn.path("recordNo").asText()).expect(200)
            .path("items").get(0).path("quantity").asInt()).isEqualTo(40);
        assertThat(clerk.get("/stock-out?recordNo=" + acceptedOut.path("recordNo").asText()).expect(200)
            .path("items").get(0).path("quantity").asInt()).isEqualTo(8);
        assertLedger(id, 1, 1, 32);
    }

    @Test
    void clientCannotSupplyStockOperatorId() throws Exception {
        String id = product(admin(), 10);
        var clerk = staff();
        clerk.send("POST", "/stock-in", in(id, "1", 10, uuid())).expect(201);
        var fakeReceipt = new LinkedHashMap<>(in(id, "1", 1, uuid()));
        var fakeShipment = new LinkedHashMap<>(out(id, 1, uuid()));
        fakeReceipt.put("operatorId", "1");
        fakeShipment.put("operatorId", "1");

        clerk.send("POST", "/stock-in", fakeReceipt).error(400, "VALIDATION_ERROR");
        clerk.send("POST", "/stock-out", fakeShipment).error(400, "VALIDATION_ERROR");
        assertLedger(id, 1, 0, 10);
    }

    @Test
    void invalidWarningThresholdDoesNotChangeProduct() throws Exception {
        var admin = admin();
        String code = "TEST-" + suffix();
        String id = admin.send("POST", "/products", productBody(code, 10)).expect(201).path("id").asText();
        var bad = new LinkedHashMap<>(productBody(code, -1));

        admin.send("PUT", "/products/" + id, bad).error(400, "VALIDATION_ERROR");
        bad.put("warningStock", 2_147_483_648L);
        admin.send("PUT", "/products/" + id, bad).error(400, "VALIDATION_ERROR");
        assertThat(admin.get("/products/" + id).expect(200).path("warningStock").asInt()).isEqualTo(10);
        assertLedger(id, 0, 0, 0);
    }

    @Test
    void storesBcryptAndNeverSerializesCredentialsInUserViews() throws Exception {
        var admin = admin();
        String username = "test_" + suffix();
        var created = admin.send("POST", "/users", newUser(username, "STAFF")).expect(201);
        String hash = jdbc.queryForObject("SELECT password FROM sys_user WHERE username = ?", String.class, username);
        var encoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        assertThat(!NEW_PASSWORD.equals(hash) && encoder.matches(NEW_PASSWORD, hash)).isTrue();

        var client = new ApiTestClient(port);
        client.login(username, NEW_PASSWORD);
        var current = client.get("/auth/me").expect(200);
        var listed = admin.get("/users?keyword=" + username).expect(200).path("items").get(0);
        for (var view : java.util.List.of(created, current, listed)) {
            assertThat(view.has("password") || view.has("passwordHash") || view.has("password_hash")).isFalse();
        }
    }

    @Test
    void applicationAccountCannotRewriteOrDeleteHistory() {
        for (String table : new String[]{"stock_in", "stock_out"}) {
            for (String sql : new String[]{"UPDATE " + table + " SET quantity = quantity WHERE id = 0",
                "DELETE FROM " + table + " WHERE id = 0"}) {
                var failure = org.junit.jupiter.api.Assertions.assertThrows(
                    org.springframework.dao.DataAccessException.class, () -> jdbc.update(sql));
                var cause = (java.sql.SQLException) failure.getMostSpecificCause();
                assertThat(cause.getErrorCode()).isEqualTo(1142);
            }
        }
    }


    @Test
    void databaseInsertFailuresRollBackBothInventoryDirections() throws Exception {
        String id = product(admin(), 10);
        var clerk = staff();
        clerk.send("POST", "/stock-in", in(id, "1", 50, uuid())).expect(201);
        // 故障注入仅连接已通过 verifyIsolation 检查的实例，生产应用无此代码或权限。
        try (var connection = testAdminConnection();
             var statement = connection.createStatement()) {
            for (boolean incoming : new boolean[]{true, false}) {
                String table = incoming ? "stock_in" : "stock_out";
                String name = incoming ? "stage4_test_fail_in" : "stage4_test_fail_out";
                int changedStock = incoming ? 57 : 43;
                statement.execute("CREATE TRIGGER " + name + " BEFORE INSERT ON " + table + " FOR EACH ROW "
                    + "BEGIN IF NEW.product_id = " + Long.parseLong(id) + " AND "
                    + "(SELECT stock FROM product WHERE product.id = NEW.product_id) = " + changedStock
                    + " THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Stage four rollback probe'; END IF; END");
                try {
                    var reply = incoming ? clerk.send("POST", "/stock-in", in(id, "1", 7, uuid()))
                                         : clerk.send("POST", "/stock-out", out(id, 7, uuid()));
                    reply.error(500, "INTERNAL_ERROR");
                    assertLedger(id, 1, 0, 50);
                } finally {
                    statement.execute("DROP TRIGGER " + name);
                }
            }
        }
    }

    @Test
    void warningBoundariesAndDashboardMatchDatabase() throws Exception {
        var admin = admin();
        var clerk = staff();
        String id = product(admin, 10);
        clerk.send("POST", "/stock-in", in(id, "1", 11, uuid())).expect(201);
        assertState(clerk, id, "NORMAL", 11);
        clerk.send("POST", "/stock-out", out(id, 1, uuid())).expect(201);
        assertState(clerk, id, "LOW", 10);
        String zeroThreshold = product(admin, 0);
        assertState(clerk, zeroThreshold, "OUT_OF_STOCK", 0);
        var warnings = clerk.get("/inventory/warnings?stockStatus=LOW").expect(200);
        assertThat(warnings.path("total").asLong()).isEqualTo(queryLong(
            "SELECT COUNT(*) FROM product WHERE status=1 AND stock>0 AND stock<=warning_stock"));
        clerk.get("/inventory/warnings?stockStatus=NORMAL").error(400, "VALIDATION_ERROR");
        var summary = clerk.get("/dashboard/summary").expect(200);
        assertThat(summary.path("productKinds").asLong()).isEqualTo(queryLong("SELECT COUNT(*) FROM product WHERE status=1"));
        assertThat(summary.path("totalStock").asLong()).isEqualTo(queryLong("SELECT COALESCE(SUM(stock),0) FROM product WHERE status=1"));
        assertThat(summary.path("warningCount").asLong()).isEqualTo(queryLong("SELECT COUNT(*) FROM product WHERE status=1 AND stock<=warning_stock"));
        var trends = clerk.get("/dashboard/trends").expect(200);
        assertThat(trends.size()).isEqualTo(7);
        LocalDate day = LocalDate.now(Queries.SHANGHAI).minusDays(6);
        for (var item : trends) {
            assertThat(item.path("date").asText()).isEqualTo(day.toString());
            assertThat(item.path("inQuantity").asLong()).isEqualTo(jdbc.queryForObject(
                "SELECT COALESCE(SUM(quantity),0) FROM stock_in WHERE DATE(created_at)=?", Long.class, day));
            assertThat(item.path("outQuantity").asLong()).isEqualTo(jdbc.queryForObject(
                "SELECT COALESCE(SUM(quantity),0) FROM stock_out WHERE DATE(created_at)=?", Long.class, day));
            day = day.plusDays(1);
        }
        assertThat(summary.path("todayIn").asLong()).isEqualTo(trends.get(6).path("inQuantity").asLong());
        assertThat(summary.path("todayOut").asLong()).isEqualTo(trends.get(6).path("outQuantity").asLong());
        long slices = 0;
        for (var slice : clerk.get("/dashboard/categories").expect(200)) {
            assertThat(slice.path("categoryId").isTextual()).isTrue();
            slices += slice.path("productCount").asLong();
        }
        assertThat(slices).isEqualTo(summary.path("productKinds").asLong());
    }

    @Test
    void dashboardFillsDayWithoutAnyRecords() throws Exception {
        LocalDate today = LocalDate.now(Queries.SHANGHAI);
        LocalDate emptyDay = today.minusDays(3);
        LocalDate movedDay = emptyDay.minusDays(20);
        // 只移动隔离库已知种子 (id<=36) 的时间，查询结束后恢复，同一事务中不修改库存。
        try (var connection = testAdminConnection()) {
            shiftSeedDay(connection, emptyDay, -20);
            try {
                var gap = staff().get("/dashboard/trends").expect(200).get(3);
                assertThat(gap.path("date").asText()).isEqualTo(emptyDay.toString());
                assertThat(gap.path("inQuantity").asLong()).isZero();
                assertThat(gap.path("outQuantity").asLong()).isZero();
            } finally {
                shiftSeedDay(connection, movedDay, 20);
            }
        }
    }

    private java.sql.Connection testAdminConnection() throws java.sql.SQLException {
        String url = "jdbc:mysql://127.0.0.1:" + System.getenv("DB_PORT") + "/" + System.getenv("DB_NAME")
            + "?connectionTimeZone=%2B08:00&forceConnectionTimeZoneToSession=true";
        return DriverManager.getConnection(url, "root", System.getenv().getOrDefault("INVENTORY_TEST_ADMIN_PASSWORD", ""));
    }

    private void shiftSeedDay(java.sql.Connection connection, LocalDate from, int days) throws java.sql.SQLException {
        connection.setAutoCommit(false);
        try {
            for (String table : new String[]{"stock_in", "stock_out"}) {
                try (var statement = connection.prepareStatement("UPDATE " + table
                        + " SET created_at = DATE_ADD(created_at, INTERVAL ? DAY) WHERE id <= 36 AND DATE(created_at) = ?")) {
                    statement.setInt(1, days);
                    statement.setObject(2, from);
                    assertThat(statement.executeUpdate()).isPositive();
                }
            }
            connection.commit();
        } finally {
            connection.rollback();
            connection.setAutoCommit(true);
        }
    }

    private java.util.List<ApiTestClient.Reply> parallel(ApiTestClient first, ApiTestClient second,
            String path, Object one, Object two) throws Exception {
        var barrier = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);
                return first.send("POST", path, one);
            });
            var b = pool.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);
                return second.send("POST", path, two);
            });
            return java.util.List.of(a.get(22, TimeUnit.SECONDS), b.get(22, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private ApiTestClient admin() throws Exception {
        var client = new ApiTestClient(port);
        client.login("demo_admin", ADMIN_PASSWORD);
        return client;
    }

    private ApiTestClient staff() throws Exception {
        var client = new ApiTestClient(port);
        client.login("demo_staff", STAFF_PASSWORD);
        return client;
    }

    private String product(ApiTestClient admin, int warning) throws Exception {
        return admin.send("POST", "/products", productBody("TEST-" + suffix(), warning)).expect(201).path("id").asText();
    }

    private Map<String, Object> productBody(String code, int warning) {
        return Map.of("productCode", code, "name", "业务校验商品" + suffix(), "categoryId", "1", "supplierId", "1",
            "unit", "件", "purchasePrice", "3.50", "salePrice", "8.25", "warningStock", warning);
    }

    private static Map<String, Object> in(String id, String supplier, Object quantity, String requestId) {
        return Map.of("productId", id, "supplierId", supplier, "quantity", quantity, "requestId", requestId);
    }

    private static Map<String, Object> out(String id, Object quantity, String requestId) {
        return Map.of("productId", id, "quantity", quantity, "requestId", requestId, "reason", "测试销售");
    }

    private static Map<String, String> newUser(String name, String role) {
        return Map.of("username", name, "password", NEW_PASSWORD, "realName", "测试帐号", "role", role);
    }

    private void assertState(ApiTestClient client, String id, String state, int qty) throws Exception {
        var item = client.get("/inventory?stockStatus=" + state + "&keyword=" + enc(
            jdbc.queryForObject("SELECT name FROM product WHERE id=?", String.class, Long.parseLong(id))))
            .expect(200).path("items").get(0);
        assertThat(item.path("id").asText()).isEqualTo(id);
        assertThat(item.path("stock").asInt()).isEqualTo(qty);
        assertThat(item.path("stockStatus").asText()).isEqualTo(state);
    }

    private int stock(String id) {
        return jdbc.queryForObject("SELECT stock FROM product WHERE id=?", Integer.class, Long.parseLong(id));
    }

    private long queryLong(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    private void assertLedger(String id, int inCount, int outCount, int expected) {
        long key = Long.parseLong(id);
        assertThat(stock(id)).isEqualTo(expected);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_in WHERE product_id=?", Integer.class, key)).isEqualTo(inCount);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_out WHERE product_id=?", Integer.class, key)).isEqualTo(outCount);
        assertThat(jdbc.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM stock_in WHERE product_id=?", Long.class, key)
            - jdbc.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM stock_out WHERE product_id=?", Long.class, key))
            .isEqualTo(expected);
    }

    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }

    private static String uuid() { return UUID.randomUUID().toString(); }

    private static String suffix() { return uuid().substring(0, 8); }
}
