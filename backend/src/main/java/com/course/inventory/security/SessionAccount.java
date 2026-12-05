package com.course.inventory.security;

import com.course.inventory.entity.UserCredential;
import com.course.inventory.vo.UserView;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public record SessionAccount(UserView user, String passwordVersion) {

    public static SessionAccount from(UserCredential row) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(row.password().getBytes(StandardCharsets.UTF_8));
            return new SessionAccount(row.view(), HexFormat.of().formatHex(hash));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    public UsernamePasswordAuthenticationToken authentication() {
        return UsernamePasswordAuthenticationToken.authenticated(this, null,
            List.of(new SimpleGrantedAuthority("ROLE_" + user.role())));
    }

    public long id() {
        return Long.parseLong(user.id());
    }
}
