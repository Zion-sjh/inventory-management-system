package com.course.inventory;

import com.course.inventory.mapper.DatabaseProbeMapper;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "INVENTORY_MYSQL_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MySqlConnectionTest {

    @Autowired DataSource dataSource;
    @Autowired DatabaseProbeMapper mapper;
    @Autowired TestRestTemplate client;

    @Test
    void jdbcConnectsToRealMySql() throws SQLException {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT @@session.time_zone")) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("MySQL");
            assertThat(connection.getMetaData().getDatabaseProductVersion()).startsWith("8.0.");
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isEqualTo("+08:00");
        }
    }

    @Test
    void mapperReadsChineseSamplesWithoutPassword() {
        assertThat(mapper.firstCategory().name()).isEqualTo("电脑配件");
        var product = mapper.firstProduct();
        assertThat(product.productCode()).isEqualTo("P001");
        assertThat(product.name()).isEqualTo("机械键盘");
        assertThat(product.stock()).isGreaterThanOrEqualTo(0);
        var user = mapper.firstUser();
        assertThat(user.username()).isEqualTo("demo_admin");
        assertThat(user.realName()).isEqualTo("演示管理员");
        assertThat(user.role()).isEqualTo("ADMIN");
    }

    @Test
    void normalHealthReportsVerifiedConnection() {
        var response = client.getForEntity("/api/health", String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).contains("UP", "MySQL 已连接");
    }
}
