package com.astrabank.service;


import com.astrabank.dto.AccountDTO;
import com.astrabank.exception.AccountNotFoundException;
import com.astrabank.model.Account;
import com.astrabank.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    /**
     * Get account with caching
     * Cache key: account number
     * TTL: configured in application.yml (5 minutes)
     */
    @Cacheable(
        value = "accounts",
        key = "#accountNumber",
        unless = "#result == null"
    )
    @Transactional(readOnly = true)
    public AccountDTO getAccount(String accountNumber) {
        log.debug("Fetching account from database: {}", accountNumber);
        
        Account account = accountRepository
            .findByAccountNumber(accountNumber)
            .orElseThrow(() -> new AccountNotFoundException(
                "Account not found: " + accountNumber
            ));

        return mapToDTO(account);
    }

    /**
     * Get account with customer details - separate cache
     */
    @Cacheable(
        value = "accounts-with-customer",
        key = "#accountNumber",
        unless = "#result == null"
    )
    @Transactional(readOnly = true)
    public AccountDTO getAccountWithCustomer(String accountNumber) {
        log.debug("Fetching account with customer from database: {}", accountNumber);
        
        Account account = accountRepository
            .findByAccountNumberWithCustomer(accountNumber)
            .orElseThrow(() -> new AccountNotFoundException(
                "Account not found: " + accountNumber
            ));

        AccountDTO dto = mapToDTO(account);
        dto.setCustomerName(account.getCustomer().getFirstName() + " " + 
                           account.getCustomer().getLastName());
        dto.setCustomerEmail(account.getCustomer().getEmail());
        
        return dto;
    }

    /**
     * Get account balance - highly cacheable, frequently accessed
     */
    @Cacheable(
        value = "account-balances",
        key = "#accountNumber"
    )
    @Transactional(readOnly = true)
    public BigDecimal getBalance(String accountNumber) {
        log.debug("Fetching balance from database: {}", accountNumber);
        
        return accountRepository
            .findByAccountNumber(accountNumber)
            .map(Account::getBalance)
            .orElseThrow(() -> new AccountNotFoundException(
                "Account not found: " + accountNumber
            ));
    }

    /**
     * Update account status - evicts multiple caches
     */
    @Caching(evict = {
        @CacheEvict(value = "accounts", key = "#accountNumber"),
        @CacheEvict(value = "accounts-with-customer", key = "#accountNumber"),
        @CacheEvict(value = "account-balances", key = "#accountNumber")
    })
    @Transactional
    public void updateAccountStatus(String accountNumber, Account.AccountStatus newStatus) {
        Account account = accountRepository
            .findByAccountNumber(accountNumber)
            .orElseThrow(() -> new AccountNotFoundException(
                "Account not found: " + accountNumber
            ));

        account.setStatus(newStatus);
        accountRepository.save(account);
        
        log.info("Updated account status: {} -> {}", accountNumber, newStatus);
    }

    /**
     * Check if account exists - lightweight query
     */
    @Transactional(readOnly = true)
    public boolean accountExists(String accountNumber) {
        return accountRepository.existsByAccountNumber(accountNumber);
    }

    private AccountDTO mapToDTO(Account account) {
        return AccountDTO.builder()
            .accountNumber(account.getAccountNumber())
            .accountType(account.getAccountType().name())
            .balance(account.getBalance())
            .currency(account.getCurrency())
            .status(account.getStatus().name())
            .createdAt(account.getCreatedAt())
            .build();
    }
}
