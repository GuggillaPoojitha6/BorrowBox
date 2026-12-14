package com.borrowbox.dto;

import com.borrowbox.enums.AccountStatus;
import com.borrowbox.enums.PreferredRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AuthDtos {

    private AuthDtos() {}

    public static class RegisterRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        private String email;

        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^[+]?[0-9\\s-]{7,20}$", message = "Please enter a valid mobile number")
        private String mobileNumber;

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        private String password;

        @NotBlank(message = "Confirm password is required")
        private String confirmPassword;

        private boolean acceptTerms = true;
        private String city;
        private String area;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getMobileNumber() { return mobileNumber; }
        public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getConfirmPassword() { return confirmPassword; }
        public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
        public boolean isAcceptTerms() { return acceptTerms; }
        public void setAcceptTerms(boolean acceptTerms) { this.acceptTerms = acceptTerms; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getArea() { return area; }
        public void setArea(String area) { this.area = area; }
    }

    public static class LoginRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        private String email;

        @NotBlank(message = "Password is required")
        private String password;

        private boolean rememberMe;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public boolean isRememberMe() { return rememberMe; }
        public void setRememberMe(boolean rememberMe) { this.rememberMe = rememberMe; }
    }

    public static class AuthResponse {
        private String token;
        private String tokenType = "Bearer";
        private UserSummaryDto user;

        public AuthResponse() {}

        public AuthResponse(String token, UserSummaryDto user) {
            this.token = token;
            this.user = user;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getTokenType() { return tokenType; }
        public void setTokenType(String tokenType) { this.tokenType = tokenType; }
        public UserSummaryDto getUser() { return user; }
        public void setUser(UserSummaryDto user) { this.user = user; }
    }

    public static class UserSummaryDto {
        private Long userId;
        private String fullName;
        private String email;
        private String mobileNumber;
        private String profileImage;
        private String city;
        private String area;
        private BigDecimal latitude;
        private BigDecimal longitude;
        private PreferredRole preferredRole;
        private boolean verified;
        private AccountStatus accountStatus;
        private List<String> roles;
        private Instant createdAt;
        private Double averageRating;
        private Long reviewCount;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getMobileNumber() { return mobileNumber; }
        public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }
        public String getProfileImage() { return profileImage; }
        public void setProfileImage(String profileImage) { this.profileImage = profileImage; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getArea() { return area; }
        public void setArea(String area) { this.area = area; }
        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
        public PreferredRole getPreferredRole() { return preferredRole; }
        public void setPreferredRole(PreferredRole preferredRole) { this.preferredRole = preferredRole; }
        public boolean isVerified() { return verified; }
        public void setVerified(boolean verified) { this.verified = verified; }
        public AccountStatus getAccountStatus() { return accountStatus; }
        public void setAccountStatus(AccountStatus accountStatus) { this.accountStatus = accountStatus; }
        public List<String> getRoles() { return roles; }
        public void setRoles(List<String> roles) { this.roles = roles; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public Double getAverageRating() { return averageRating; }
        public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
        public Long getReviewCount() { return reviewCount; }
        public void setReviewCount(Long reviewCount) { this.reviewCount = reviewCount; }
    }

    public static class ForgotPasswordRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        private String email;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
    }

    public static class ForgotPasswordResponse {
        private String info;
        private String resetToken;

        public ForgotPasswordResponse(String info, String resetToken) {
            this.info = info;
            this.resetToken = resetToken;
        }

        public String getInfo() { return info; }
        public void setInfo(String info) { this.info = info; }
        public String getResetToken() { return resetToken; }
        public void setResetToken(String resetToken) { this.resetToken = resetToken; }
    }

    public static class ResetPasswordRequest {
        @NotBlank(message = "Reset token is required")
        private String token;

        @NotBlank(message = "New password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        private String newPassword;

        @NotBlank(message = "Confirm password is required")
        private String confirmPassword;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
        public String getConfirmPassword() { return confirmPassword; }
        public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    }

    public static class OAuthStatusDto {
        private boolean googleConfigured;
        private boolean githubConfigured;
        private String message;

        public OAuthStatusDto() {}
        public OAuthStatusDto(boolean googleConfigured, boolean githubConfigured, String message) {
            this.googleConfigured = googleConfigured;
            this.githubConfigured = githubConfigured;
            this.message = message;
        }

        public boolean isGoogleConfigured() { return googleConfigured; }
        public void setGoogleConfigured(boolean googleConfigured) { this.googleConfigured = googleConfigured; }
        public boolean isGithubConfigured() { return githubConfigured; }
        public void setGithubConfigured(boolean githubConfigured) { this.githubConfigured = githubConfigured; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
