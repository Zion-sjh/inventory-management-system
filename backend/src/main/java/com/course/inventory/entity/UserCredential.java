package com.course.inventory.entity;

import com.course.inventory.vo.UserView;
import java.time.LocalDateTime;

/** 内部认证行。密码哈希不进入 HTTP 响应或会话对象。 */
public record UserCredential(String id, String username, String password, String realName,
                             String role, int status, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public UserView view() {
        return new UserView(id, username, realName, role, status, createdAt, updatedAt);
    }

    @Override
    public String toString() {
        return "UserCredential(id=" + id + ")";
    }
}
