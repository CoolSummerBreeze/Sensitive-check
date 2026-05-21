package com.github.houbb.sensitive.word.server.dto.auth;

public class AuthResponse {

    private String token;
    private UserAccountResponse user;

    public AuthResponse() {
    }

    public AuthResponse(String token, UserAccountResponse user) {
        this.token = token;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public UserAccountResponse getUser() {
        return user;
    }

    public void setUser(UserAccountResponse user) {
        this.user = user;
    }
}
