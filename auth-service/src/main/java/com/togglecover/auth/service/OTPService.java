package com.togglecover.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class OTPService {

    private final RedisTemplate<String, String> redisTemplate;
    private static final long OTP_EXPIRATION_MINUTES = 5;
    private static final long OTP_RESEND_WAIT_SECONDS = 60;

    public String generateOTP(String phone) {
        // Generate 6-digit OTP
        String otp = String.format("%06d", (int) (Math.random() * 1000000));
        storeOTP(phone, otp);

        // Log OTP for development (in production, send via SMS)
        log.info("Generated OTP for {}: {}", phone, otp);

        return otp;
    }

    public void storeOTP(String phone, String otp) {
        String key = getOTPKey(phone);
        redisTemplate.opsForValue().set(key, otp, OTP_EXPIRATION_MINUTES, TimeUnit.MINUTES);

        // Store timestamp for rate limiting
        String timestampKey = getTimestampKey(phone);
        redisTemplate.opsForValue().set(timestampKey,
                String.valueOf(System.currentTimeMillis()),
                OTP_RESEND_WAIT_SECONDS, TimeUnit.SECONDS);
    }

    public boolean verifyOTP(String phone, String otp) {
        String key = getOTPKey(phone);
        String storedOtp = redisTemplate.opsForValue().get(key);

        if (storedOtp == null) {
            return false;
        }

        boolean isValid = storedOtp.equals(otp);

        // Remove OTP after verification attempt
        if (isValid) {
            redisTemplate.delete(key);
        }

        return isValid;
    }

    public boolean canResendOTP(String phone) {
        String timestampKey = getTimestampKey(phone);
        String timestamp = redisTemplate.opsForValue().get(timestampKey);

        if (timestamp == null) {
            return true;
        }

        long lastSentTime = Long.parseLong(timestamp);
        long currentTime = System.currentTimeMillis();
        long elapsedSeconds = (currentTime - lastSentTime) / 1000;

        return elapsedSeconds >= OTP_RESEND_WAIT_SECONDS;
    }

    public void clearOTP(String phone) {
        String key = getOTPKey(phone);
        redisTemplate.delete(key);
    }

    private String getOTPKey(String phone) {
        return "otp:" + phone;
    }

    private String getTimestampKey(String phone) {
        return "otp:timestamp:" + phone;
    }

    public int getRemainingOTPTime(String phone) {
        String key = getOTPKey(phone);
        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return ttl != null ? ttl.intValue() : 0;
    }
}