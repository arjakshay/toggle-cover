package com.togglecover.wallet.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "payment")
public class PaymentConfig {
    private String defaultGateway = "RAZORPAY";
    private List<String> supportedCurrencies = List.of("INR", "USD", "EUR");
    private BigDecimal maxDepositAmount = new BigDecimal("100000");

    // Razorpay
    private String razorpayKeyId;
    private String razorpayKeySecret;
    private String razorpayWebhookSecret;

    // Stripe
    private String stripeSecretKey;
    private String stripePublishableKey;
    private String stripeWebhookSecret;

    // PayPal
    private String paypalClientId;
    private String paypalClientSecret;
    private String paypalMode = "sandbox";
}