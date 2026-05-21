package com.github.houbb.sensitive.word.server.config;

import com.github.houbb.sensitive.word.server.auth.AuthException;
import com.github.houbb.sensitive.word.server.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuthExceptionHandler {

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthException(AuthException e) {
        HttpStatus status = resolveStatus(e.getMessage());
        return ResponseEntity.status(status).body(ApiResponse.error(e.getMessage()));
    }

    private HttpStatus resolveStatus(String message) {
        if (message == null) {
            return HttpStatus.BAD_REQUEST;
        }
        if (message.startsWith("Role ")) {
            return HttpStatus.FORBIDDEN;
        }
        if (message.startsWith("Authentication")
                || message.startsWith("Invalid")
                || message.startsWith("Account disabled")) {
            return HttpStatus.UNAUTHORIZED;
        }
        return HttpStatus.BAD_REQUEST;
    }
}
