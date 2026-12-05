package com.course.inventory.security;

import com.course.inventory.entity.UserCredential;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record CredentialDetails(UserCredential row) implements UserDetails {

    @Override public String getUsername() { return row.username(); }

    @Override public String getPassword() { return row.password(); }

    @Override public boolean isEnabled() { return row.status() == 1; }

    @Override
    public List<SimpleGrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + row.role()));
    }
}
