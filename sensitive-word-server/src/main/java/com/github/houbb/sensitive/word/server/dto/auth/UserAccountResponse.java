package com.github.houbb.sensitive.word.server.dto.auth;

import com.github.houbb.sensitive.word.server.common.UserRole;
import com.github.houbb.sensitive.word.server.domain.UserAccount;

public class UserAccountResponse {

    private Long id;
    private String username;
    private UserRole role;

    public static UserAccountResponse from(UserAccount userAccount) {
        UserAccountResponse response = new UserAccountResponse();
        response.id = userAccount.getId();
        response.username = userAccount.getUsername();
        response.role = userAccount.getRole();
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }
}
