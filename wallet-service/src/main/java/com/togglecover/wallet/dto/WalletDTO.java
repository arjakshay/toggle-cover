package com.togglecover.wallet.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.togglecover.wallet.model.Wallet;

@Data
public class WalletDTO {
    private String id;
    private String userId;
    private BigDecimal balance;
    private BigDecimal lockedAmount;
    private Wallet.WalletStatus status;
    private String currency;
    private List<Wallet.Transaction> transactions;
    private List<Wallet.Reward> rewards;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}