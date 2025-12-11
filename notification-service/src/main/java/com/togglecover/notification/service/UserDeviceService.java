package com.togglecover.notification.service;

import com.togglecover.notification.model.UserDevice;
import com.togglecover.notification.repository.UserDeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserDeviceService {

    private final UserDeviceRepository userDeviceRepository;

    public List<String> getUserFcmTokens(String userId) {
        return userDeviceRepository.findByUserIdAndActiveTrue(userId)
                .stream()
                .map(UserDevice::getFcmToken)
                .filter(token -> token != null && !token.trim().isEmpty())
                .collect(Collectors.toList());
    }

    public void removeFcmToken(String userId, String fcmToken) {
        userDeviceRepository.findByUserIdAndFcmToken(userId, fcmToken)
                .ifPresent(device -> {
                    device.setActive(false);
                    userDeviceRepository.save(device);
                    log.info("Deactivated FCM token for user {}: {}", userId, fcmToken);
                });
    }

    public void saveOrUpdateToken(String userId, String fcmToken, String deviceType, String deviceModel) {
        userDeviceRepository.findByFcmToken(fcmToken)
                .ifPresentOrElse(
                        existingDevice -> {
                            // Update existing device record
                            existingDevice.setUserId(userId);
                            existingDevice.setDeviceType(deviceType);
                            existingDevice.setDeviceModel(deviceModel);
                            existingDevice.setActive(true);
                            userDeviceRepository.save(existingDevice);
                            log.info("Updated existing FCM token for user {}", userId);
                        },
                        () -> {
                            // Create new device record
                            UserDevice newDevice = UserDevice.builder()
                                    .userId(userId)
                                    .fcmToken(fcmToken)
                                    .deviceType(deviceType)
                                    .deviceModel(deviceModel)
                                    .active(true)
                                    .build();
                            userDeviceRepository.save(newDevice);
                            log.info("Saved new FCM token for user {}", userId);
                        }
                );
    }

    public void deactivateAllUserTokens(String userId) {
        List<UserDevice> devices = userDeviceRepository.findByUserId(userId);
        devices.forEach(device -> device.setActive(false));
        userDeviceRepository.saveAll(devices);
        log.info("Deactivated all FCM tokens for user {}", userId);
    }

    public int countActiveDevices(String userId) {
        return userDeviceRepository.countByUserIdAndActiveTrue(userId);
    }
}