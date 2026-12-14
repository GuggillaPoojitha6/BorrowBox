package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.AuthDtos;
import com.borrowbox.dto.UserDtos;
import com.borrowbox.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<AuthDtos.UserSummaryDto>> getProfile() {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile()));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<AuthDtos.UserSummaryDto>> updateProfile(
            @Valid @RequestBody UserDtos.UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", userService.updateProfile(request)));
    }

    @PutMapping("/location")
    public ResponseEntity<ApiResponse<AuthDtos.UserSummaryDto>> updateLocation(
            @Valid @RequestBody UserDtos.UpdateLocationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Location updated", userService.updateLocation(request)));
    }

    @PutMapping("/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody UserDtos.ChangePasswordRequest request) {
        userService.changePassword(request);
        return ResponseEntity.ok(ApiResponse.ok("Password updated successfully", null));
    }

    @PostMapping(value = "/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AuthDtos.UserSummaryDto>> uploadProfileImage(
            @RequestParam("image") MultipartFile image) {
        return ResponseEntity.ok(ApiResponse.ok("Profile photo updated", userService.updateProfileImage(image)));
    }

    @GetMapping("/{id}/public")
    public ResponseEntity<ApiResponse<UserDtos.PublicUserDto>> getPublicProfile(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getPublicProfile(id)));
    }
}
