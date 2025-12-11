package com.togglecover.wallet.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "wallets")
public class Wallet {
    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    @Builder.Default
    private BigDecimal balance = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal lockedAmount = BigDecimal.ZERO;

    @Builder.Default
    private WalletStatus status = WalletStatus.ACTIVE;

    private String currency;

    @Builder.Default
    private List<Transaction> transactions = new ArrayList<>();

    @Builder.Default
    private List<Reward> rewards = new ArrayList<>();

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Transaction {
        private String id;
        private String referenceId;
        private TransactionType type;
        private BigDecimal amount;
        private BigDecimal balanceBefore;
        private BigDecimal balanceAfter;
        private String description;
        private String paymentMethod;
        private String paymentId;
        private TransactionStatus status;
        private String failureReason;
        private LocalDateTime createdAt;

        private String metadata; // JSON string for additional data
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Reward {
        private String id;
        private String rewardType; // SIGNUP_BONUS, REFERRAL, STREAK_BONUS, HEALTH_QUIZ
        private BigDecimal amount;
        private String description;
        private LocalDateTime earnedAt;
        private LocalDateTime expiresAt;
        private Boolean isClaimed;
        private LocalDateTime claimedAt;
    }

    public enum WalletStatus {
        ACTIVE, SUSPENDED, CLOSED
    }

    public enum TransactionType {
        DEPOSIT, WITHDRAWAL, PREMIUM_DEDUCTION, CLAIM_PAYOUT, REFUND,
        REWARD, CASHBACK, REFERRAL_BONUS, PENALTY
    }

    public enum TransactionStatus {
        PENDING, COMPLETED, FAILED, CANCELLED
    }
}