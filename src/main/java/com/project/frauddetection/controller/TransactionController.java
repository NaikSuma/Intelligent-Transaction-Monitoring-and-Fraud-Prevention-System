
package com.project.frauddetection.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.project.frauddetection.model.RiskResponse;
import com.project.frauddetection.model.Transaction;
import com.project.frauddetection.repository.TransactionRepository;
import com.project.frauddetection.service.TransactionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final TransactionRepository transactionRepository;

    // Constructor injection
    public TransactionController(
            TransactionService transactionService,
            TransactionRepository transactionRepository) {

        this.transactionService = transactionService;
        this.transactionRepository = transactionRepository;
    }

    // ADD TRANSACTION
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/add")
    public RiskResponse addTransaction(
            @Valid @RequestBody Transaction txn) {

        return transactionService.processTransaction(txn);
    }

    // GET TRANSACTIONS BY ACCOUNT ID
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    @GetMapping("/{accountId}")
    public List<Transaction> getTransactions(
            @PathVariable Long accountId) {

        return transactionRepository
                .findByFromAccount_AccountId(accountId);
    }
}
