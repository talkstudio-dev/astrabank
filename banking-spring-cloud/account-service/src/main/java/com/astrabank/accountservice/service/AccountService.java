package com.astrabank.accountservice.service;

import com.astrabank.accountservice.domain.Account;
import com.astrabank.accountservice.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AccountService {

    private final AccountRepository repo;

    public AccountService(AccountRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public Account create(String iban, BigDecimal initialBalance) {
        return repo.save(new Account(iban, initialBalance));
    }

    @Transactional(readOnly = true)
    public Account getByIban(String iban) {
        return repo.findByIban(iban)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + iban));
    }

    @Transactional
    public void applyTransfer(String fromIban, String toIban, BigDecimal amount) {
        var from = getByIban(fromIban);
        var to = getByIban(toIban);

        from.debit(amount);
        to.credit(amount);

        // JPA dirty-checking will flush both updates atomically.
    }
}