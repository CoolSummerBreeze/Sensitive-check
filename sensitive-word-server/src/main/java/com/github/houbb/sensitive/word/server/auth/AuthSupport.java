package com.github.houbb.sensitive.word.server.auth;

import com.github.houbb.sensitive.word.server.common.UserRole;
import com.github.houbb.sensitive.word.server.domain.UserAccount;
import com.github.houbb.sensitive.word.server.repository.UserAccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthSupport {

    private final UserAccountRepository userAccountRepository;

    public AuthSupport(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public CurrentUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CurrentUser)) {
            throw new AuthException("Authentication required");
        }
        CurrentUser currentUser = (CurrentUser) authentication.getPrincipal();
        UserAccount userAccount = userAccountRepository.findById(currentUser.getId())
                .orElseThrow(() -> new AuthException("Authentication required"));
        if (!Boolean.TRUE.equals(userAccount.getEnabled())) {
            throw new AuthException("Authentication required");
        }
        return new CurrentUser(userAccount.getId(), userAccount.getUsername(), userAccount.getRole());
    }

    public CurrentUser requireRole(UserRole role) {
        CurrentUser currentUser = currentUser();
        if (currentUser.getRole() != role) {
            throw new AuthException("Role " + role.name() + " required");
        }
        return currentUser;
    }

    public CurrentUser requireUser() {
        return requireRole(UserRole.USER);
    }

    public CurrentUser requireAdmin() {
        return requireRole(UserRole.ADMIN);
    }
}
