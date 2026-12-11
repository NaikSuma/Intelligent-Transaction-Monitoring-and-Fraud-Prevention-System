
package com.project.frauddetection.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.frauddetection.model.Transaction;
import com.project.frauddetection.model.Account;
import com.project.frauddetection.model.RiskResponse;
import com.project.frauddetection.model.Alert;

import com.project.frauddetection.repository.TransactionRepository;
import com.project.frauddetection.repository.AccountRepository;
import com.project.frauddetection.repository.AlertRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class TransactionService {

    private static final Logger logger =
            LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AlertRepository alertRepository;
    private final FraudDetectionService fraudDetectionService;

    @Value("${fraud.threshold}")
    private int threshold;

    // Constructor injection
    public TransactionService(
            TransactionRepository transactionRepository,
            AccountRepository accountRepository,
            AlertRepository alertRepository,
            FraudDetectionService fraudDetectionService) {

        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.alertRepository = alertRepository;
        this.fraudDetectionService = fraudDetectionService;
    }

    @Transactional
    public RiskResponse processTransaction(Transaction txn) {

        // Validate sender account
        if (txn.getFromAccount() == null ||
                txn.getFromAccount().getAccountId() == null) {
            throw new IllegalArgumentException("Sender account is required");
        }

        Long accountId = txn.getFromAccount().getAccountId();

        logger.info("Processing transaction from account {}", accountId);

        // Fetch account
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        // Check whether account is blocked
        if ("BLOCKED".equalsIgnoreCase(account.getStatus())) {
            logger.warn("Transaction rejected. Account {} is BLOCKED", accountId);
            throw new RuntimeException("Transaction rejected: Account is blocked");
        }

        // Validate account creation date
        if (account.getCreatedAt() == null) {
            throw new IllegalStateException("Account creation date is missing");
        }

        // Set transaction timestamp
        txn.setTimestamp(LocalDateTime.now());

        // Fetch previous transactions before saving current transaction
        List<Transaction> transactions =
                transactionRepository.findByFromAccount_AccountId(accountId);

        List<Transaction> sameIpTransactions =
                transactionRepository.findByIpAddress(txn.getIpAddress());

        List<Transaction> sameDeviceTransactions =
                transactionRepository.findByDeviceId(txn.getDeviceId());

        // Calculate account age
        int accountAgeDays = (int) ChronoUnit.DAYS.between(
                account.getCreatedAt(),
                LocalDateTime.now()
        );

        // Calculate base risk
        RiskResponse response =
                fraudDetectionService.calculateRiskWithReasons(
                        transactions, accountAgeDays);

        int risk = response.getRisk();
        List<String> reasons = response.getReasons();

        // High transaction amount detection
        if (txn.getAmount() > 50000) {
            risk += 30;
            reasons.add("High transaction amount");
        }

        // Compare with historical average transaction amount
        double averageAmount = transactions.stream()
                .mapToDouble(Transaction::getAmount)
                .average()
                .orElse(0);

        if (averageAmount > 0 && txn.getAmount() > averageAmount * 3) {
            risk += 25;
            reasons.add("Transaction amount significantly higher than average");
        }

        // New IP detection
        boolean newIp = transactions.stream()
                .filter(t -> t.getIpAddress() != null)
                .noneMatch(t -> t.getIpAddress().equals(txn.getIpAddress()));

        if (newIp) {
            risk += 15;
            reasons.add("New IP address detected");
        }

        // Repeated IP detection
        if (sameIpTransactions.size() > 5) {
            risk += 40;
            reasons.add("Same IP used across accounts");
        }

        // New device detection
        boolean newDevice = transactions.stream()
                .filter(t -> t.getDeviceId() != null)
                .noneMatch(t -> t.getDeviceId().equals(txn.getDeviceId()));

        if (newDevice) {
            risk += 15;
            reasons.add("New device detected");
        }

        // Repeated device detection
        if (sameDeviceTransactions.size() > 5) {
            risk += 40;
            reasons.add("Same device used across accounts");
        }

        // Keep risk score within 0-100
        risk = Math.min(risk, 100);

        logger.info("Final risk score: {}", risk);
        logger.info("Risk reasons: {}", reasons);

        // Save transaction
        transactionRepository.save(txn);

        // Update account risk score
        account.setRiskScore(risk);

        // Generate alert and block account if risk exceeds threshold
        if (risk > threshold) {

            account.setStatus("BLOCKED");

            Alert alert = new Alert();
            alert.setAccountId(account.getAccountId());
            alert.setRiskScore(risk);
            alert.setReason(String.join(", ", reasons));
            alert.setTimestamp(LocalDateTime.now());

            alertRepository.save(alert);

            logger.warn("Account {} BLOCKED due to high risk {}",
                    account.getAccountId(), risk);
        }

        // Save account changes
        accountRepository.save(account);

        logger.info("Transaction processing completed for account {}", accountId);

        return new RiskResponse(risk, reasons);
    }
}
