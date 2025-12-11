package com.togglecover.wallet.controller;

import com.togglecover.common.dto.ApiResponse;
import com.togglecover.wallet.dto.WalletDTO;
import com.togglecover.wallet.model.Wallet;
import com.togglecover.wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallet", description = "Wallet management endpoints")
public class WalletController {

    private final WalletService walletService;

    @Operation(summary = "Get wallet details")
    @GetMapping
    public ResponseEntity<ApiResponse<WalletDTO>> getWallet(
            @RequestHeader("X-User-Id") String userId) {
        WalletDTO wallet = walletService.getWallet(userId);
        return ResponseEntity.ok(ApiResponse.success(wallet));
    }

    @Operation(summary = "Add money to wallet")
    @PostMapping("/add-money")
    public ResponseEntity<ApiResponse<WalletDTO>> addMoney(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam BigDecimal amount,
            @RequestParam String paymentMethod) {
        WalletDTO wallet = walletService.addMoney(userId, amount, paymentMethod);
        return ResponseEntity.ok(ApiResponse.success("Payment initiated", wallet));
    }

    @Operation(summary = "Confirm payment")
    @PostMapping("/confirm-payment")
    public ResponseEntity<ApiResponse<WalletDTO>> confirmPayment(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam String paymentId,
            @RequestParam String orderId) {
        WalletDTO wallet = walletService.confirmPayment(userId, paymentId, orderId);
        return ResponseEntity.ok(ApiResponse.success("Payment confirmed", wallet));
    }

    @Operation(summary = "Get wallet balance")
    @GetMapping("/balance")
    public ResponseEntity<ApiResponse<BigDecimal>> getBalance(
            @RequestHeader("X-User-Id") String userId) {
        BigDecimal balance = walletService.getBalance(userId);
        return ResponseEntity.ok(ApiResponse.success(balance));
    }

    @Operation(summary = "Get transaction history")
    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<List<Wallet.Transaction>>> getTransactionHistory(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<Wallet.Transaction> transactions = walletService.getTransactionHistory(userId, page, size);
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }

    @Operation(summary = "Claim reward")
    @PostMapping("/rewards/{rewardId}/claim")
    public ResponseEntity<ApiResponse<WalletDTO>> claimReward(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String rewardId) {
        WalletDTO wallet = walletService.claimReward(userId, rewardId);
        return ResponseEntity.ok(ApiResponse.success("Reward claimed successfully", wallet));
    }
}