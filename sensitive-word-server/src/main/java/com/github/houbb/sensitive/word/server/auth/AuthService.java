package com.github.houbb.sensitive.word.server.auth;

import com.github.houbb.sensitive.word.server.common.UserRole;
import com.github.houbb.sensitive.word.server.domain.UserAccount;
import com.github.houbb.sensitive.word.server.dto.auth.AuthRequest;
import com.github.houbb.sensitive.word.server.dto.auth.AuthResponse;
import com.github.houbb.sensitive.word.server.dto.auth.UserAccountResponse;
import com.github.houbb.sensitive.word.server.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserAccountRepository userAccountRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse register(AuthRequest request, UserRole role) {
        String username = normalizeUsername(request.getUsername());
        String password = normalizePassword(request.getPassword());
        if (userAccountRepository.existsByUsername(username)) {
            throw new AuthException("Username already exists");
        }

        UserAccount userAccount = new UserAccount();
        userAccount.setUsername(username);
        userAccount.setPasswordHash(passwordEncoder.encode(password));
        userAccount.setRole(role);
        userAccount.setEnabled(Boolean.TRUE);
        UserAccount saved = userAccountRepository.save(userAccount);
        return toAuthResponse(saved);
    }

    @Transactional
    public AuthResponse login(AuthRequest request, UserRole role) {
        String username = normalizeUsername(request.getUsername());
        String password = normalizePassword(request.getPassword());
        UserAccount userAccount = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new AuthException("Invalid username or password"));
        if (userAccount.getRole() != role) {
            throw new AuthException("Invalid username or password");
        }
        if (!Boolean.TRUE.equals(userAccount.getEnabled())) {
            throw new AuthException("Account disabled");
        }
        if (!passwordEncoder.matches(password, userAccount.getPasswordHash())) {
            throw new AuthException("Invalid username or password");
        }

        userAccount.setLastLoginAt(LocalDateTime.now());
        return toAuthResponse(userAccount);
    }

    @Transactional(readOnly = true)
    public UserAccountResponse currentUser(CurrentUser currentUser, UserRole role) {
        if (currentUser.getRole() != role) {
            throw new AuthException("Role " + role.name() + " required");
        }
        UserAccount userAccount = userAccountRepository.findById(currentUser.getId())
                .orElseThrow(() -> new AuthException("User not found"));
        if (userAccount.getRole() != role || !Boolean.TRUE.equals(userAccount.getEnabled())) {
            throw new AuthException("Authentication required");
        }
        return UserAccountResponse.from(userAccount);
    }

    private AuthResponse toAuthResponse(UserAccount userAccount) {
        return new AuthResponse(jwtTokenProvider.createToken(userAccount), UserAccountResponse.from(userAccount));
    }

    private String normalizeUsername(String username) {
        if (!StringUtils.hasText(username)) {
            throw new AuthException("Username is required");
        }
        String normalized = username.trim();
        if (normalized.length() > 64) {
            throw new AuthException("Username must be at most 64 characters");
        }
        return normalized;
    }

    private String normalizePassword(String password) {
        if (!StringUtils.hasText(password)) {
            throw new AuthException("Password is required");
        }
        if (password.length() < 6) {
            throw new AuthException("Password must be at least 6 characters");
        }
        return password;
    }
}
