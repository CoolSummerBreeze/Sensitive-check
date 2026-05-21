package com.github.houbb.sensitive.word.server.auth;

import com.github.houbb.sensitive.word.server.common.UserRole;

import java.security.Principal;

public class CurrentUser implements Principal {

    private final Long id;
    private final String username;
    private final UserRole role;

    public CurrentUser(Long id, String username, UserRole role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    @Override
    public String getName() {
        return username;
    }

    public String getUsername() {
        return username;
    }

    public UserRole getRole() {
        return role;
    }
}
