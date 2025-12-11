package com.togglecover.wallet.service;

import com.togglecover.common.exception.PaymentProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Slf4j
public class CircuitBreakerService {

    public <T> T executePaymentGatewayCall(Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            log.error("Circuit breaker caught exception: {}", e.getMessage(), e);
            throw new PaymentProcessingException("Payment service temporarily unavailable", e);
        }
    }
}