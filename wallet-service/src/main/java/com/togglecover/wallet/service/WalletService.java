package com.togglecover.wallet.service;

import com.togglecover.common.exception.InsufficientBalanceException;
import com.togglecover.common.exception.ResourceNotFoundException;
import com.togglecover.common.exception.PaymentProcessingException;
import com.togglecover.wallet.dto.WalletDTO;
import com.togglecover.wallet.model.Wallet;
import com.togglecover.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final ModelMapper modelMapper;
    private final PaymentService paymentService;

    public WalletDTO getWallet(String userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseGet(() -> createNewWallet(userId));

        return modelMapper.map(wallet, WalletDTO.class);
    }

    @Transactional
    public WalletDTO createWallet(String userId) {
        Wallet wallet = createNewWallet(userId);
        return modelMapper.map(wallet, WalletDTO.class);
    }

    @Transactional
    private Wallet createNewWallet(String userId) {
        Wallet wallet = Wallet.builder()
                .userId(userId)
                .balance(BigDecimal.ZERO)
                .lockedAmount(BigDecimal.ZERO)
                .status(Wallet.WalletStatus.ACTIVE)
                .currency("INR")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        wallet = walletRepository.save(wallet);
        log.info("Created wallet for user: {}", userId);
        return wallet;
    }

    @Transactional
    public WalletDTO addMoney(String userId, BigDecimal amount, String paymentMethod) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Wallet newWallet = Wallet.builder()
                            .userId(userId)
                            .balance(BigDecimal.ZERO)
                            .lockedAmount(BigDecimal.ZERO)
                            .status(Wallet.WalletStatus.ACTIVE)
                            .currency("INR")
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build();
                    return walletRepository.save(newWallet);
                });

        // Create payment intent with PaymentService
        String paymentId = paymentService.createPaymentIntent(amount, wallet.getCurrency(), userId);

        // Add transaction as pending
        Wallet.Transaction transaction = Wallet.Transaction.builder()
                .id(UUID.randomUUID().toString())
                .referenceId(paymentId)
                .type(Wallet.TransactionType.DEPOSIT)
                .amount(amount)
                .balanceBefore(wallet.getBalance())
                .balanceAfter(wallet.getBalance().add(amount))
                .description("Wallet deposit via " + paymentMethod)
                .paymentMethod(paymentMethod)
                .paymentId(paymentId)
                .status(Wallet.TransactionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        wallet.getTransactions().add(transaction);
        wallet.setUpdatedAt(LocalDateTime.now());

        wallet = walletRepository.save(wallet);

        return modelMapper.map(wallet, WalletDTO.class);
    }

    @Transactional
    public WalletDTO confirmPayment(String userId, String paymentId, String orderId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        // Verify payment with PaymentService
        boolean paymentVerified = paymentService.verifyPayment(paymentId, orderId, "");

        if (!paymentVerified) {
            throw new RuntimeException("Payment verification failed");
        }

        // Find the pending transaction
        Optional<Wallet.Transaction> transactionOpt = wallet.getTransactions().stream()
                .filter(t -> t.getPaymentId().equals(paymentId))
                .findFirst();

        if (transactionOpt.isPresent()) {
            Wallet.Transaction transaction = transactionOpt.get();
            transaction.setStatus(Wallet.TransactionStatus.COMPLETED);

            // Update wallet balance
            BigDecimal newBalance = wallet.getBalance().add(transaction.getAmount());
            wallet.setBalance(newBalance);
        }

        wallet.setUpdatedAt(LocalDateTime.now());
        wallet = walletRepository.save(wallet);

        log.info("Payment confirmed for user: {}, amount: {}", userId,
                wallet.getTransactions().stream()
                        .filter(t -> t.getPaymentId().equals(paymentId))
                        .findFirst()
                        .map(Wallet.Transaction::getAmount)
                        .orElse(BigDecimal.ZERO));

        return modelMapper.map(wallet, WalletDTO.class);
    }

    @Transactional
    public WalletDTO deductPremium(String userId, BigDecimal amount, String referenceId, String description) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance for premium deduction");
        }

        BigDecimal newBalance = wallet.getBalance().subtract(amount);

        Wallet.Transaction transaction = Wallet.Transaction.builder()
                .id(UUID.randomUUID().toString())
                .referenceId(referenceId)
                .type(Wallet.TransactionType.PREMIUM_DEDUCTION)
                .amount(amount.negate())
                .balanceBefore(wallet.getBalance())
                .balanceAfter(newBalance)
                .description(description)
                .status(Wallet.TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build();

        wallet.setBalance(newBalance);
        wallet.getTransactions().add(transaction);
        wallet.setUpdatedAt(LocalDateTime.now());

        wallet = walletRepository.save(wallet);

        log.info("Premium deducted for user: {}, amount: {}", userId, amount);

        return modelMapper.map(wallet, WalletDTO.class);
    }

    @Transactional
    public WalletDTO addReward(String userId, BigDecimal amount, String rewardType, String description) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        Wallet.Reward reward = Wallet.Reward.builder()
                .id(UUID.randomUUID().toString())
                .rewardType(rewardType)
                .amount(amount)
                .description(description)
                .earnedAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusDays(30))
                .isClaimed(false)
                .build();

        wallet.getRewards().add(reward);
        wallet.setUpdatedAt(LocalDateTime.now());

        wallet = walletRepository.save(wallet);

        log.info("Reward added for user: {}, type: {}, amount: {}", userId, rewardType, amount);

        return modelMapper.map(wallet, WalletDTO.class);
    }

    @Transactional
    public WalletDTO claimReward(String userId, String rewardId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        Wallet.Reward reward = wallet.getRewards().stream()
                .filter(r -> r.getId().equals(rewardId) && !r.getIsClaimed())
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Reward not found or already claimed"));

        if (reward.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Reward has expired");
        }

        // Add reward amount to balance
        BigDecimal newBalance = wallet.getBalance().add(reward.getAmount());

        // Create transaction for reward claim
        Wallet.Transaction transaction = Wallet.Transaction.builder()
                .id(UUID.randomUUID().toString())
                .referenceId(rewardId)
                .type(Wallet.TransactionType.REWARD)
                .amount(reward.getAmount())
                .balanceBefore(wallet.getBalance())
                .balanceAfter(newBalance)
                .description("Claimed reward: " + reward.getDescription())
                .status(Wallet.TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build();

        // Update reward status
        reward.setIsClaimed(true);
        reward.setClaimedAt(LocalDateTime.now());

        // Update wallet
        wallet.setBalance(newBalance);
        wallet.getTransactions().add(transaction);
        wallet.setUpdatedAt(LocalDateTime.now());

        wallet = walletRepository.save(wallet);

        log.info("Reward claimed for user: {}, rewardId: {}, amount: {}",
                userId, rewardId, reward.getAmount());

        return modelMapper.map(wallet, WalletDTO.class);
    }

    public BigDecimal getBalance(String userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        return wallet.getBalance();
    }

    public List<Wallet.Transaction> getTransactionHistory(String userId, int page, int size) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        return wallet.getTransactions().stream()
                .sorted((t1, t2) -> t2.getCreatedAt().compareTo(t1.getCreatedAt()))
                .skip((long) page * size)
                .limit(size)
                .collect(Collectors.toList());
    }
}