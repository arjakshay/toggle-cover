package com.togglecover.auth.service;

import com.togglecover.auth.dto.UpdateProfileRequest;
import com.togglecover.auth.dto.UserResponse;
import com.togglecover.auth.model.User;
import com.togglecover.auth.repository.UserRepository;
import com.togglecover.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;

    public UserResponse getUserById(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        return modelMapper.map(user, UserResponse.class);
    }

    public UserResponse getUserByPhone(String phone) {
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("User", "phone", phone));
        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public UserResponse updateUserProfile(String userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Update fields if provided
        if (request.getName() != null) {
            user.setName(request.getName());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getAge() != null) {
            user.setAge(request.getAge());
        }
        if (request.getCity() != null) {
            user.setCity(request.getCity());
        }
        if (request.getState() != null) {
            user.setState(request.getState());
        }
        if (request.getGigPlatforms() != null) {
            user.setGigPlatforms(request.getGigPlatforms());
        }

        user.setUpdatedAt(LocalDateTime.now());
        user = userRepository.save(user);

        log.info("User profile updated: {}", userId);
        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public UserResponse updateUserRole(String userId, User.UserRole role) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setRole(role);
        user.setUpdatedAt(LocalDateTime.now());
        user = userRepository.save(user);

        log.info("User role updated: {} -> {}", userId, role);
        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public UserResponse updateUserStatus(String userId, User.UserStatus status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setStatus(status);
        user.setUpdatedAt(LocalDateTime.now());
        user = userRepository.save(user);

        log.info("User status updated: {} -> {}", userId, status);
        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public UserResponse addDevice(String userId, User.DeviceInfo deviceInfo) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Check if device already exists
        boolean deviceExists = user.getDevices().stream()
                .anyMatch(device -> device.getDeviceId().equals(deviceInfo.getDeviceId()));

        if (!deviceExists) {
            user.getDevices().add(deviceInfo);
            user.setUpdatedAt(LocalDateTime.now());
            user = userRepository.save(user);
            log.info("Device added for user {}: {}", userId, deviceInfo.getDeviceId());
        }

        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public UserResponse removeDevice(String userId, String deviceId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.getDevices().removeIf(device -> device.getDeviceId().equals(deviceId));
        user.setUpdatedAt(LocalDateTime.now());
        user = userRepository.save(user);

        log.info("Device removed for user {}: {}", userId, deviceId);
        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public UserResponse updateKYCStatus(String userId, User.KYCStatus kycStatus) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setKycStatus(kycStatus);
        user.setUpdatedAt(LocalDateTime.now());
        user = userRepository.save(user);

        log.info("KYC status updated for user {}: {}", userId, kycStatus);
        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public UserResponse updateHealthDeclaration(String userId, User.HealthDeclaration healthDeclaration) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        healthDeclaration.setDeclaredAt(LocalDateTime.now());
        user.setHealthDeclaration(healthDeclaration);
        user.setUpdatedAt(LocalDateTime.now());
        user = userRepository.save(user);

        log.info("Health declaration updated for user: {}", userId);
        return modelMapper.map(user, UserResponse.class);
    }

    @Transactional
    public void changePassword(String userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new RuntimeException("Current password is incorrect");
        }

        // Update password
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("Password changed for user: {}", userId);
    }

    public List<UserResponse> getUsersByRole(User.UserRole role) {
        List<User> users = userRepository.findByRole(role);
        return users.stream()
                .map(user -> modelMapper.map(user, UserResponse.class))
                .collect(Collectors.toList());
    }

    public List<UserResponse> getUsersByStatus(User.UserStatus status) {
        List<User> users = userRepository.findByStatus(status);
        return users.stream()
                .map(user -> modelMapper.map(user, UserResponse.class))
                .collect(Collectors.toList());
    }

    public List<UserResponse> getUsersByGigPlatform(String gigPlatform) {
        List<User> users = userRepository.findByGigPlatform(gigPlatform);
        return users.stream()
                .map(user -> modelMapper.map(user, UserResponse.class))
                .collect(Collectors.toList());
    }

    public long countUsersByRole(User.UserRole role) {
        return userRepository.countByRole(role);
    }

    public long countUsersByStatus(User.UserStatus status) {
        return userRepository.countByStatus(status);
    }

    @Transactional
    public void deleteUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setStatus(User.UserStatus.DELETED);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("User marked as deleted: {}", userId);
    }
}