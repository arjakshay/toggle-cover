package com.togglecover.wallet.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.togglecover.common.exception.PaymentProcessingException;
import com.togglecover.wallet.config.PaymentConfig;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentConfig paymentConfig;
    private final PaymentLogService paymentLogService;
    private final CircuitBreakerService circuitBreakerService;

    // Razorpay client - lazy initialization
    private RazorpayClient razorpayClient;

    /**
     * Creates a payment intent for wallet deposit
     */
    @Transactional
    @Retryable(
            value = {PaymentProcessingException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public String createPaymentIntent(BigDecimal amount, String currency, String userId) {
        // Use circuit breaker pattern for payment gateway calls
        return circuitBreakerService.executePaymentGatewayCall(() -> {
            try {
                validatePaymentRequest(amount, currency);

                // Convert to smallest currency unit (paise for INR)
                int amountInSubunits = convertToSubunits(amount, currency);

                // Create order based on configured payment gateway
                String gateway = paymentConfig.getDefaultGateway();
                String paymentId;

                switch (gateway.toUpperCase()) {
                    case "RAZORPAY":
                        paymentId = createRazorpayOrder(amountInSubunits, currency, userId);
                        break;
                    case "STRIPE":
                        paymentId = createStripePaymentIntent(amountInSubunits, currency, userId);
                        break;
                    case "PAYPAL":
                        paymentId = createPayPalOrder(amount, currency, userId);
                        break;
                    case "MOCK": // ADD MOCK GATEWAY
                        paymentId = createMockPayment(amount, currency, userId);
                        break;
                    default:
                        throw new PaymentProcessingException("Unsupported payment gateway: " + gateway);
                }

                // Log the payment request
                paymentLogService.logPaymentRequest(
                        userId, amount, currency, paymentId,
                        paymentId, "PENDING", gateway
                );

                return paymentId;

            } catch (Exception e) {
                log.error("Failed to create payment intent for user {}: {}", userId, e.getMessage(), e);
                paymentLogService.logPaymentFailure(userId, amount, currency, e.getMessage());
                throw new PaymentProcessingException("Payment intent creation failed: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Verifies payment completion
     */
    @Transactional
    public boolean verifyPayment(String paymentId, String orderId, String signature) {
        try {
            if (signature == null || signature.trim().isEmpty()) {
                signature = ""; // Default empty signature for local testing
            }

            validateVerificationParameters(paymentId, orderId, signature);

            // Determine gateway from payment/order ID pattern
            String gateway = detectPaymentGateway(paymentId, orderId);

            boolean isVerified;
            Map<String, Object> verificationDetails = new HashMap<>();

            switch (gateway.toUpperCase()) {
                case "RAZORPAY":
                    isVerified = verifyRazorpayPayment(paymentId, orderId, signature, verificationDetails);
                    break;
                case "STRIPE":
                    isVerified = verifyStripePayment(paymentId, verificationDetails);
                    break;
                case "PAYPAL":
                    isVerified = verifyPayPalPayment(orderId, verificationDetails);
                    break;
                case "MOCK": // ADD MOCK VERIFICATION
                    isVerified = verifyMockPayment(paymentId, verificationDetails);
                    break;
                default:
                    throw new PaymentProcessingException("Unknown payment gateway for verification");
            }

            if (isVerified) {
                // Fetch payment details for logging
                PaymentDetails paymentDetails = fetchPaymentDetails(paymentId, gateway);

                // Update payment log
                paymentLogService.updatePaymentStatus(
                        paymentId, "COMPLETED",
                        paymentDetails.getCapturedAmount(),
                        paymentDetails.getCurrency(),
                        verificationDetails
                );

                return true;
            } else {
                paymentLogService.updatePaymentStatus(paymentId, "FAILED", null, null, verificationDetails);
                return false;
            }

        } catch (Exception e) {
            log.error("Payment verification failed for paymentId {}: {}", paymentId, e.getMessage(), e);
            throw new PaymentProcessingException("Payment verification failed: " + e.getMessage(), e);
        }
    }

    /**
     * Refunds a payment
     */
    @Transactional
    @Retryable(
            value = {PaymentProcessingException.class},
            maxAttempts = 2,
            backoff = @Backoff(delay = 2000)
    )
    public RefundResult refundPayment(String paymentId, BigDecimal amount, String reason) {
        return circuitBreakerService.executePaymentGatewayCall(() -> {
            try {
                String gateway = detectPaymentGateway(paymentId, null);
                RefundResult refundResult;

                switch (gateway.toUpperCase()) {
                    case "RAZORPAY":
                        refundResult = processRazorpayRefund(paymentId, amount, reason);
                        break;
                    case "STRIPE":
                        refundResult = processStripeRefund(paymentId, amount, reason);
                        break;
                    case "MOCK": // ADD MOCK REFUND
                        refundResult = processMockRefund(paymentId, amount, reason);
                        break;
                    default:
                        throw new PaymentProcessingException("Refund not supported for gateway: " + gateway);
                }

                // Log refund
                paymentLogService.logRefund(paymentId, amount, reason, refundResult.getRefundId());

                return refundResult;

            } catch (Exception e) {
                log.error("Refund failed for payment {}: {}", paymentId, e.getMessage(), e);
                throw new PaymentProcessingException("Refund processing failed: " + e.getMessage(), e);
            }
        });
    }

    // ============== GATEWAY IMPLEMENTATIONS ==============

    private String createRazorpayOrder(int amount, String currency, String userId) throws RazorpayException {
        initializeRazorpayClient();

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amount);
        orderRequest.put("currency", currency);
        orderRequest.put("receipt", "txn_" + System.currentTimeMillis());
        orderRequest.put("payment_capture", true);

        // Add customer notes
        JSONObject notes = new JSONObject();
        notes.put("userId", userId);
        notes.put("purpose", "WALLET_DEPOSIT");
        orderRequest.put("notes", notes);

        Order order = razorpayClient.orders.create(orderRequest);
        return order.get("id");
    }

    private String createStripePaymentIntent(int amount, String currency, String userId) {
        // Mock implementation - replace with actual Stripe API calls
        return "pi_" + UUID.randomUUID().toString().substring(0, 26);
    }

    private String createPayPalOrder(BigDecimal amount, String currency, String userId) {
        // Mock implementation for PayPal
        return "PAY-" + UUID.randomUUID().toString().substring(0, 20);
    }

    private String createMockPayment(BigDecimal amount, String currency, String userId) {
        // Mock payment for local development
        return "mock_pay_" + UUID.randomUUID().toString().substring(0, 16);
    }

    private boolean verifyRazorpayPayment(String paymentId, String orderId, String signature,
                                          Map<String, Object> details) {
        try {
            initializeRazorpayClient();

            // Verify signature
            String payload = orderId + "|" + paymentId;
            String calculatedSignature = calculateHmacSHA256(payload, paymentConfig.getRazorpayWebhookSecret());

            if (!calculatedSignature.equals(signature)) {
                log.warn("Signature mismatch for payment {}: expected {}, got {}",
                        paymentId, calculatedSignature, signature);
                return false;
            }

            // Fetch payment details from Razorpay
            com.razorpay.Payment payment = razorpayClient.payments.fetch(paymentId);

            details.put("razorpayPaymentId", payment.get("id"));
            details.put("status", payment.get("status"));
            details.put("method", payment.get("method"));
            details.put("captured", payment.get("captured"));
            details.put("email", payment.get("email"));

            return "captured".equals(payment.get("status")) &&
                    (Boolean) payment.get("captured");

        } catch (Exception e) {
            log.error("Razorpay verification failed: {}", e.getMessage(), e);
            return false;
        }
    }

    private boolean verifyStripePayment(String paymentId, Map<String, Object> details) {
        // Mock verification - implement with Stripe SDK
        details.put("stripePaymentId", paymentId);
        details.put("status", "succeeded");
        details.put("verified", true);
        return true;
    }

    private boolean verifyPayPalPayment(String orderId, Map<String, Object> details) {
        // Mock verification for PayPal
        details.put("paypalOrderId", orderId);
        details.put("status", "COMPLETED");
        details.put("verified", true);
        return true;
    }

    private boolean verifyMockPayment(String paymentId, Map<String, Object> details) {
        // Mock verification for local development
        details.put("mockPaymentId", paymentId);
        details.put("status", "SUCCESS");
        details.put("verified", true);
        return true;
    }

    private RefundResult processRazorpayRefund(String paymentId, BigDecimal amount, String reason)
            throws RazorpayException {
        initializeRazorpayClient();

        JSONObject refundRequest = new JSONObject();
        if (amount != null) {
            refundRequest.put("amount", convertToSubunits(amount, "INR"));
        }
        refundRequest.put("speed", "normal");
        refundRequest.put("receipt", "refund_" + System.currentTimeMillis());

        JSONObject notes = new JSONObject();
        notes.put("reason", reason);
        notes.put("initiatedBy", "SYSTEM");
        refundRequest.put("notes", notes);

        com.razorpay.Refund refund = razorpayClient.payments.refund(paymentId, refundRequest);

        return RefundResult.builder()
                .refundId(refund.get("id"))
                .paymentId(paymentId)
                .amount(new BigDecimal(refund.get("amount").toString())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP))
                .status(refund.get("status").toString())
                .speed(refund.get("speed").toString())
                .createdAt(LocalDateTime.now())
                .build();
    }

    private RefundResult processStripeRefund(String paymentId, BigDecimal amount, String reason) {
        // Mock implementation
        return RefundResult.builder()
                .refundId("re_" + UUID.randomUUID().toString().substring(0, 16))
                .paymentId(paymentId)
                .amount(amount)
                .status("succeeded")
                .speed("standard")
                .createdAt(LocalDateTime.now())
                .build();
    }

    private RefundResult processMockRefund(String paymentId, BigDecimal amount, String reason) {
        // Mock refund for local development
        return RefundResult.builder()
                .refundId("mock_refund_" + UUID.randomUUID().toString().substring(0, 12))
                .paymentId(paymentId)
                .amount(amount)
                .status("COMPLETED")
                .speed("instant")
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ============== UTILITY METHODS ==============

    private void validatePaymentRequest(BigDecimal amount, String currency) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        if (paymentConfig.getMaxDepositAmount() != null &&
                amount.compareTo(paymentConfig.getMaxDepositAmount()) > 0) {
            throw new IllegalArgumentException(
                    String.format("Amount exceeds maximum limit of %s",
                            paymentConfig.getMaxDepositAmount())
            );
        }

        if (paymentConfig.getSupportedCurrencies() != null &&
                !paymentConfig.getSupportedCurrencies().contains(currency)) {
            throw new IllegalArgumentException("Unsupported currency: " + currency);
        }
    }

    private void validateVerificationParameters(String paymentId, String orderId, String signature) {
        if (paymentId == null || paymentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment ID is required");
        }
    }

    private String detectPaymentGateway(String paymentId, String orderId) {
        if (paymentId != null) {
            if (paymentId.startsWith("pay_") || paymentId.startsWith("order_")) {
                return "RAZORPAY";
            } else if (paymentId.startsWith("pi_") || paymentId.startsWith("ch_")) {
                return "STRIPE";
            } else if (paymentId.startsWith("PAY-") || paymentId.startsWith("ORDER-")) {
                return "PAYPAL";
            } else if (paymentId.startsWith("mock_")) {
                return "MOCK";
            }
        }

        if (orderId != null) {
            if (orderId.startsWith("order_")) {
                return "RAZORPAY";
            } else if (orderId.startsWith("mock_")) {
                return "MOCK";
            }
        }

        // Default to configured gateway
        return paymentConfig.getDefaultGateway() != null ?
                paymentConfig.getDefaultGateway() : "MOCK";
    }

    private int convertToSubunits(BigDecimal amount, String currency) {
        // Different currencies have different subunits
        int multiplier = 100; // Default for most currencies (paise, cents)

        if ("JPY".equals(currency) || "KRW".equals(currency)) {
            multiplier = 1; // Yen and Won don't have subunits
        } else if ("BHD".equals(currency) || "KWD".equals(currency)) {
            multiplier = 1000; // Bahraini Dinar, Kuwaiti Dinar
        }

        return amount.multiply(BigDecimal.valueOf(multiplier)).intValue();
    }

    private String calculateHmacSHA256(String data, String secret)
            throws NoSuchAlgorithmException, InvalidKeyException {
        if (secret == null || secret.isEmpty()) {
            return ""; // Return empty for local testing
        }

        Mac sha256HMAC = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        sha256HMAC.init(secretKey);

        byte[] hash = sha256HMAC.doFinal(data.getBytes(StandardCharsets.UTF_8));

        // Convert to hex
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }

        return hexString.toString();
    }

    private void initializeRazorpayClient() throws RazorpayException {
        if (razorpayClient == null &&
                paymentConfig.getRazorpayKeyId() != null &&
                paymentConfig.getRazorpayKeySecret() != null) {
            synchronized (this) {
                if (razorpayClient == null) {
                    razorpayClient = new RazorpayClient(
                            paymentConfig.getRazorpayKeyId(),
                            paymentConfig.getRazorpayKeySecret()
                    );
                }
            }
        }
    }

    // ============== SUPPORTING CLASSES ==============

    @Data
    @Builder
    public static class RefundResult {
        private String refundId;
        private String paymentId;
        private BigDecimal amount;
        private String status;
        private String speed;
        private LocalDateTime createdAt;
    }

    public enum PaymentStatus {
        PENDING, PROCESSING, SUCCEEDED, FAILED, REFUNDED, UNKNOWN
    }

    @Data
    @Builder
    private static class PaymentDetails {
        private BigDecimal capturedAmount;
        private String currency;
        private String status;
        private String paymentMethod;
        private LocalDateTime capturedAt;
    }

    // Mock method - implement based on actual gateway
    private PaymentDetails fetchPaymentDetails(String paymentId, String gateway) {
        return PaymentDetails.builder()
                .capturedAmount(new BigDecimal("1000.00"))
                .currency("INR")
                .status("captured")
                .paymentMethod("card")
                .capturedAt(LocalDateTime.now())
                .build();
    }
}