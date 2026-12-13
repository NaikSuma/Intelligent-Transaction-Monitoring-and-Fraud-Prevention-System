
package com.project.frauddetection.controller;

import java.time.LocalDateTime;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.project.frauddetection.model.Account;
import com.project.frauddetection.repository.AccountRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountRepository accountRepository;

    // Constructor injection
    public AccountController(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    // GET ACCOUNT BY ID
    @PreAuthorize("hasRole('ADMIN') or hasRole('ANALYST')")
    @GetMapping("/{id}")
    public Account getAccountById(@PathVariable Long id) {

        return accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
    }

    // ADD ACCOUNT - ADMIN ONLY
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/add")
    public Account addAccount(@Valid @RequestBody Account account) {

        account.setRiskScore(0);
        account.setStatus("ACTIVE");
        account.setCreatedAt(LocalDateTime.now());

        return accountRepository.save(account);
    }

    // UNBLOCK ACCOUNT - ADMIN ONLY
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/unblock/{id}")
    public String unblock(@PathVariable Long id) {

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        account.setStatus("ACTIVE");
        accountRepository.save(account);

        return "Account unblocked successfully";
    }
}
