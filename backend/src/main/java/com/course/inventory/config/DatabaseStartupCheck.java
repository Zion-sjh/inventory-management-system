package com.course.inventory.config;

import com.course.inventory.mapper.DatabaseProbeMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

@Component
@Profile("!bootstrap")
public class DatabaseStartupCheck {

    private final DatabaseProbeMapper mapper;

    public DatabaseStartupCheck(DatabaseProbeMapper mapper) {
        this.mapper = mapper;
    }

    @PostConstruct
    void verifyDatabase() {
        try {
            mapper.ping();
            mapper.firstCategory();
            mapper.firstProduct();
            mapper.firstUser();
        } catch (DataAccessException exception) {
            throw new IllegalStateException("MySQL 检查失败，请核对数据库连接配置、初始化脚本和应用账号权限。");
        }
    }
}
