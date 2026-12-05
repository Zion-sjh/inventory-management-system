package com.course.inventory.controller;

import com.course.inventory.mapper.DatabaseProbeMapper;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final boolean bootstrap;
    private final ObjectProvider<DatabaseProbeMapper> mapper;

    public HealthController(Environment environment, ObjectProvider<DatabaseProbeMapper> mapper) {
        this.bootstrap = environment.acceptsProfiles(Profiles.of("bootstrap"));
        this.mapper = mapper;
    }

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, String>> health() {
        if (bootstrap) {
            return ResponseEntity.ok(Map.of("status", "UP", "database", "未验证（健康检查不代表数据库连接成功）"));
        }
        try {
            mapper.getObject().ping();
            return ResponseEntity.ok(Map.of("status", "UP", "database", "MySQL 已连接"));
        } catch (DataAccessException exception) {
            return ResponseEntity.status(503).body(Map.of("status", "DOWN", "database", "MySQL 不可用"));
        }
    }
}
