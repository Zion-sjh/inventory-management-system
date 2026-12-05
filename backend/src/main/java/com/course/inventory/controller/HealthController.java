package com.course.inventory.controller;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
public class HealthController {
 @GetMapping("/api/health")
 public Map<String,String> health() { return Map.of("status","UP","database","未验证（健康检查不代表数据库连接成功）"); }
}
