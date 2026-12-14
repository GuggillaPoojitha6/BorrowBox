package com.borrowbox.service;

import com.borrowbox.dto.AuthDtos;
import com.borrowbox.entity.BlacklistedToken;
import com.borrowbox.entity.PasswordResetToken;
import com.borrowbox.entity.Role;
import com.borrowbox.entity.User;
import com.borrowbox.enums.AccountStatus;
import com.borrowbox.enums.RoleName;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ConflictException;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.repository.BlacklistedTokenRepository;
import com.borrowbox.repository.PasswordResetTokenRepository;
import com.borrowbox.repository.RoleRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.JwtUtil;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BlacklistedTokenRepository blacklistedTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final DtoMapper dtoMapper;

    @Value("${borrowbox.auth.password-reset-mode:DEV_PREVIEW}")
    private String passwordResetMode;

    @Value("${borrowbox.oauth2.google-configured:false}")
    private boolean googleOAuthConfigured;

    @Value("${borrowbox.oauth2.github-configured:false}")
    private boolean githubOAuthConfigured;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            BlacklistedTokenRepository blacklistedTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtUtil jwtUtil,
            DtoMapper dtoMapper) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.blacklistedTokenRepository = blacklistedTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (!request.isAcceptTerms()) {
            throw new BadRequestException("You must accept the Terms and Conditions to register");
        }
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match");
        }
        if (userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new ConflictException("An account with this email already exists");
        }

        Role userRole = roleRepository.findByRoleName(RoleName.USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.USER)));

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setMobileNumber(request.getMobileNumber().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setCity(trimOrNull(request.getCity()));
        user.setArea(trimOrNull(request.getArea()));
        user.setVerified(true);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setRoles(Set.of(userRole));

        User saved = userRepository.save(user);
        List<String> roles = saved.getRoles().stream().map(r -> r.getRoleName().name()).toList();
        String token = jwtUtil.generateToken(saved.getUserId(), saved.getEmail(), roles, false);
        return new AuthDtos.AuthResponse(token, dtoMapper.toUserSummary(saved));
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));

        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Your account is suspended. Please contact support.");
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword())
        );

        List<String> roles = user.getRoles().stream().map(r -> r.getRoleName().name()).toList();
        String token = jwtUtil.generateToken(user.getUserId(), user.getEmail(), roles, request.isRememberMe());
        return new AuthDtos.AuthResponse(token, dtoMapper.toUserSummary(user));
    }

    public AuthDtos.AuthResponse adminLogin(AuthDtos.LoginRequest request) {
        AuthDtos.AuthResponse response = login(request);
        boolean isAdmin = response.getUser().getRoles() != null
                && response.getUser().getRoles().contains("ADMIN");
        if (!isAdmin) {
            throw new ForbiddenException("Access denied: this login portal is restricted to BorrowBox Administrators");
        }
        return response;
    }

    public AuthDtos.OAuthStatusDto getOAuthStatus() {
        String msg = (!googleOAuthConfigured && !githubOAuthConfigured)
                ? "Google and GitHub OAuth2 client credentials are not configured in this local environment. Configure GOOGLE_CLIENT_ID / GITHUB_CLIENT_ID in application.yml to enable social login."
                : "OAuth2 provider(s) configured.";
        return new AuthDtos.OAuthStatusDto(googleOAuthConfigured, githubOAuthConfigured, msg);
    }

    @Transactional
    public void logout(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return;
        }
        String rawToken = authHeader.substring(7).trim();
        try {
            Instant expiresAt = jwtUtil.extractExpiration(rawToken);
            String tokenHash = jwtUtil.sha256Hex(rawToken);
            if (!blacklistedTokenRepository.existsByTokenHash(tokenHash)) {
                BlacklistedToken blacklisted = new BlacklistedToken();
                blacklisted.setTokenHash(tokenHash);
                blacklisted.setExpiresAt(expiresAt);
                blacklistedTokenRepository.save(blacklisted);
            }
            blacklistedTokenRepository.deleteByExpiresAtBefore(Instant.now());
        } catch (Exception ignored) {
            // Already expired or invalid token
        }
    }

    public AuthDtos.UserSummaryDto getCurrentUser() {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found"));
        return dtoMapper.toUserSummary(user);
    }

    @Transactional
    public AuthDtos.ForgotPasswordResponse initiatePasswordReset(AuthDtos.ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        var userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return new AuthDtos.ForgotPasswordResponse(
                    "If an account exists for that email, password recovery instructions have been generated.",
                    null
            );
        }

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(userOpt.get());
        resetToken.setToken(UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        resetToken.setExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
        resetToken.setUsed(false);
        passwordResetTokenRepository.save(resetToken);

        String previewToken = "DEV_PREVIEW".equalsIgnoreCase(passwordResetMode) ? resetToken.getToken() : null;
        String msg = previewToken != null
                ? "Password reset code generated (no external SMTP configured; shown below in DEV_PREVIEW mode)."
                : "If an account exists for that email, password recovery instructions have been sent.";
        return new AuthDtos.ForgotPasswordResponse(msg, previewToken);
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match");
        }
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.getToken().trim())
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset code"));
        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This password reset code has expired or already been used");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
