package com.borrowbox.service;

import com.borrowbox.dto.AuthDtos;
import com.borrowbox.dto.UserDtos;
import com.borrowbox.entity.User;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final DtoMapper dtoMapper;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            FileStorageService fileStorageService,
            DtoMapper dtoMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
        this.dtoMapper = dtoMapper;
    }

    public AuthDtos.UserSummaryDto getProfile() {
        return dtoMapper.toUserSummary(findCurrentUser());
    }

    @Transactional
    public AuthDtos.UserSummaryDto updateProfile(UserDtos.UpdateProfileRequest request) {
        User user = findCurrentUser();
        user.setFullName(request.getFullName().trim());
        user.setMobileNumber(request.getMobileNumber().trim());
        user.setCity(trimOrNull(request.getCity()));
        user.setArea(trimOrNull(request.getArea()));
        if (request.getLatitude() != null) user.setLatitude(request.getLatitude());
        if (request.getLongitude() != null) user.setLongitude(request.getLongitude());
        if (request.getPreferredRole() != null) {
            user.setPreferredRole(request.getPreferredRole());
        }
        return dtoMapper.toUserSummary(userRepository.save(user));
    }

    @Transactional
    public AuthDtos.UserSummaryDto updateLocation(UserDtos.UpdateLocationRequest request) {
        User user = findCurrentUser();
        if (request.getCity() != null) user.setCity(trimOrNull(request.getCity()));
        if (request.getArea() != null) user.setArea(trimOrNull(request.getArea()));
        if (request.getLatitude() != null) user.setLatitude(request.getLatitude());
        if (request.getLongitude() != null) user.setLongitude(request.getLongitude());
        if (request.getPreferredRole() != null) {
            user.setPreferredRole(request.getPreferredRole());
        }
        return dtoMapper.toUserSummary(userRepository.save(user));
    }

    @Transactional
    public void changePassword(UserDtos.ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("New passwords do not match");
        }
        User user = findCurrentUser();
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public AuthDtos.UserSummaryDto updateProfileImage(MultipartFile file) {
        User user = findCurrentUser();
        String oldImage = user.getProfileImage();
        String newUrl = fileStorageService.storeImage(file, "profiles");
        user.setProfileImage(newUrl);
        User saved = userRepository.save(user);
        if (oldImage != null) {
            fileStorageService.deleteImageIfLocal(oldImage);
        }
        return dtoMapper.toUserSummary(saved);
    }

    public UserDtos.PublicUserDto getPublicProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return dtoMapper.toPublicUser(user, false);
    }

    public User findCurrentUser() {
        Long userId = SecurityUtils.getCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
