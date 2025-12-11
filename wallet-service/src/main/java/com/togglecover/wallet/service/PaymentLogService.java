package com.togglecover.wallet.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
@Slf4j
public class PaymentLogService {

    public void logPaymentRequest(String userId, BigDecimal amount, String currency,
                                  String paymentId, String orderId, String status, String gateway) {
        log.info("Payment Request - User: {}, Amount: {} {}, PaymentId: {}, Gateway: {}, Status: {}",
                userId, amount, currency, paymentId, gateway, status);
    }

    public void updatePaymentStatus(String paymentId, String status, BigDecimal amount,
                                    String currency, Map<String, Object> details) {
        log.info("Payment Update - PaymentId: {}, Status: {}, Amount: {} {}",
                paymentId, status, amount, currency);
    }

    public void logPaymentFailure(String userId, BigDecimal amount, String currency, String error) {
        log.error("Payment Failed - User: {}, Amount: {} {}, Error: {}",
                userId, amount, currency, error);
    }

    public void logRefund(String paymentId, BigDecimal amount, String reason, String refundId) {
        log.info("Refund Processed - PaymentId: {}, Amount: {}, Reason: {}, RefundId: {}",
                paymentId, amount, reason, refundId);
    }
}