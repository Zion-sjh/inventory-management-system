package com.course.inventory.dto;

import com.course.inventory.common.Queries;
import com.course.inventory.exception.ApiProblem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class UserRequests {

    private static final String USERNAME = "[A-Za-z0-9_]{3,32}";

    private UserRequests() {}

    public record Login(@NotBlank @Pattern(regexp = USERNAME) String username,
                        @NotBlank @Size(max = 72) String password) {
        public Login {
            username = normalizeUsername(username);
        }
        @Override public String toString() { return "Login"; }
    }

    public record Create(@NotBlank @Pattern(regexp = USERNAME) String username,
                         @NotBlank @Size(max = 50) String realName,
                         @NotBlank @Pattern(regexp = "ADMIN|STAFF") String role,
                         @NotBlank @Size(min = 8, max = 72) String password) {
        public Create {
            username = normalizeUsername(username);
            realName = Queries.trimmed(realName);
        }
        @Override public String toString() { return "CreateUser"; }
    }

    public record Update(@NotBlank @Size(max = 50) String realName,
                         @NotBlank @Pattern(regexp = "ADMIN|STAFF") String role) {
        public Update {
            realName = Queries.trimmed(realName);
        }
    }

    public record Password(@NotBlank @Size(min = 8, max = 72) String password) {
        @Override public String toString() { return "PasswordReset"; }
    }

    public static void checkPasswordBytes(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiProblem.invalid("密码不能超过 72 个 UTF-8 字节");
        }
    }

    private static String normalizeUsername(String raw) {
        String value = Queries.trimmed(raw);
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }
}
