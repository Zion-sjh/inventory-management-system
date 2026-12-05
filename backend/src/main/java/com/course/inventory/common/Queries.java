package com.course.inventory.common;

import com.course.inventory.exception.ApiProblem;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Map;

public final class Queries {

    public static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private Queries() {}

    public record Paging(int page, int pageSize) {
        public long offset() {
            return (page - 1L) * pageSize;
        }
    }

    public record Dates(LocalDateTime from, LocalDateTime until) {}

    public static Paging paging(Map<String, String> q) {
        int page = number(q.getOrDefault("page", "1"), 1, Integer.MAX_VALUE);
        int size = number(q.getOrDefault("pageSize", "20"), 1, 100);
        return new Paging(page, size);
    }

    public static long id(String value) {
        try {
            if (value != null && value.matches("[0-9]{1,19}")) {
                long id = Long.parseLong(value);
                if (id > 0) return id;
            }
        } catch (NumberFormatException ignored) {
            // 超过 BIGINT 上限。
        }
        throw ApiProblem.invalid("ID 必须为正整数");
    }

    public static Long optionalId(String value) {
        return value == null ? null : id(value);
    }

    public static Integer status(Map<String, String> q) {
        return q.containsKey("status") ? number(q.get("status"), 0, 1) : null;
    }

    private static int number(String value, int min, int max) {
        try {
            if (value.matches("[0-9]{1,10}")) {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) return number;
            }
        } catch (NumberFormatException ignored) {
            // 范围错误统一为 400。
        }
        throw ApiProblem.invalid("分页或状态参数不合法");
    }

    public static String trimmed(String value) {
        if (value == null) return null;
        String text = value.strip();
        return text.isEmpty() ? null : text;
    }

    public static String keyword(Map<String, String> q) {
        String value = trimmed(q.get("keyword"));
        if (value == null) return null;
        if (value.length() > 100) throw ApiProblem.invalid("搜索关键词不能超过 100 字符");
        // 单独转义 LIKE 通配符，搜索内容完全由参数绑定传入。
        return "%" + value.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    public static String choice(String value, String... valid) {
        if (value != null && !Arrays.asList(valid).contains(value)) {
            throw ApiProblem.invalid("筛选值不合法");
        }
        return value;
    }

    public static Dates dates(Map<String, String> q) {
        LocalDate from = day(q.get("from"));
        LocalDate to = day(q.get("to"));
        if (from != null && to != null && from.isAfter(to)) {
            throw ApiProblem.invalid("开始日期不能晚于结束日期");
        }
        return new Dates(from == null ? null : from.atStartOfDay(),
            to == null ? null : to.plusDays(1).atStartOfDay());
    }

    private static LocalDate day(String value) {
        if (value == null) return null;
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw ApiProblem.invalid("日期格式应为 yyyy-MM-dd");
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() >= 1000 && date.isBefore(LocalDate.of(9999, 12, 31))) return date;
        } catch (java.time.DateTimeException ignored) {
            // 不合法的年月日。
        }
        throw ApiProblem.invalid("日期超出支持范围");
    }
}
