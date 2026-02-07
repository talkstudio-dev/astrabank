package com.astrabank.service;


import com.astrabank.dto.TransferRequest;
import com.astrabank.dto.TransferResponse;
import com.astrabank.exception.AccountNotFoundException;
import com.astrabank.exception.DuplicateTransactionException;
import com.astrabank.exception.InsufficientFundsException;
import com.astrabank.model.Account;
import com.astrabank.model.Transaction;
import com.astrabank.repository.AccountRepository;
import com.astrabank.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;

import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final RedissonClient redissonClient;
    private final TransactionAuditService auditService;

    /**
     * Transfer money between accounts with:
     * - Distributed locking to prevent concurrent transfers on same accounts
     * - Pessimistic locking at database level
     * - Optimistic locking via @Version
     * - Idempotency to prevent duplicate transactions
     * - Retry mechanism for transient failures
     * - Cache invalidation for affected accounts
     */
    @Transactional(
        isolation = Isolation.READ_COMMITTED,
        timeout = 30,
        rollbackFor = Exception.class
    )
    @Retryable(
        retryFor = {org.springframework.dao.OptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    @Caching(evict = {
        @CacheEvict(value = "accounts", key = "#request.fromAccountNumber"),
        @CacheEvict(value = "accounts", key = "#request.toAccountNumber")
    })
    public TransferResponse transfer(TransferRequest request) {
        log.info("Processing transfer: {} -> {}, amount: {}",
            request.getFromAccountNumber(),
            request.getToAccountNumber(),
            request.getAmount());

        // 1. Check for duplicate transaction using idempotency key
        if (request.getIdempotencyKey() != null) {
            transactionRepository.findByIdempotencyKey(request.getIdempotencyKey())
                .ifPresent(existing -> {
                    throw new DuplicateTransactionException(
                        "Transaction already processed: " + existing.getTransactionReference()
                    );
                });
        }

        // 2. Acquire distributed locks to prevent concurrent transfers
        // Always lock in consistent order to prevent deadlocks
        String lockKey1 = "account:lock:" + 
            (request.getFromAccountNumber().compareTo(request.getToAccountNumber()) < 0 
                ? request.getFromAccountNumber() 
                : request.getToAccountNumber());
        String lockKey2 = "account:lock:" + 
            (request.getFromAccountNumber().compareTo(request.getToAccountNumber()) < 0 
                ? request.getToAccountNumber() 
                : request.getFromAccountNumber());

        RLock lock1 = redissonClient.getLock(lockKey1);
        RLock lock2 = redissonClient.getLock(lockKey2);

        try {
            // Try to acquire locks with timeout
            boolean locked1 = lock1.tryLock(5, 10, TimeUnit.SECONDS);
            boolean locked2 = lock2.tryLock(5, 10, TimeUnit.SECONDS);

            if (!locked1 || !locked2) {
                throw new IllegalStateException("Could not acquire locks for transfer");
            }

            return executeTransfer(request);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Transfer interrupted", e);
        } finally {
            // Release locks in reverse order
            if (lock2.isHeldByCurrentThread()) {
                lock2.unlock();
            }
            if (lock1.isHeldByCurrentThread()) {
                lock1.unlock();
            }
        }
    }

    /**
     * Execute the actual transfer with pessimistic locking
     */
    private TransferResponse executeTransfer(TransferRequest request) {
        // 3. Create transaction record
        Transaction transaction = Transaction.builder()
            .transactionReference(generateTransactionReference())
            .transactionType(Transaction.TransactionType.TRANSFER)
            .amount(request.getAmount())
            .currency("USD")
            .status(Transaction.TransactionStatus.PENDING)
            .description(request.getDescription())
            .idempotencyKey(request.getIdempotencyKey())
            .build();

        transaction = transactionRepository.save(transaction);
        auditService.logTransactionCreated(transaction);

        try {
            // 4. Load accounts with pessimistic write lock
            Account fromAccount = accountRepository
                .findByAccountNumberWithLock(request.getFromAccountNumber())
                .orElseThrow(() -> new AccountNotFoundException(
                    "Source account not found: " + request.getFromAccountNumber()
                ));

            Account toAccount = accountRepository
                .findByAccountNumberWithLock(request.getToAccountNumber())
                .orElseThrow(() -> new AccountNotFoundException(
                    "Destination account not found: " + request.getToAccountNumber()
                ));

            // 5. Validate and execute transfer
            validateTransfer(fromAccount, toAccount, request.getAmount());

            // Update transaction with account references
            transaction.setFromAccount(fromAccount);
            transaction.setToAccount(toAccount);
            transaction.setStatus(Transaction.TransactionStatus.PROCESSING);
            transactionRepository.save(transaction);

            // 6. Execute debit and credit (entities have validation logic)
            fromAccount.debit(request.getAmount());
            toAccount.credit(request.getAmount());

            // 7. Save accounts (optimistic locking will fail if version changed)
            accountRepository.save(fromAccount);
            accountRepository.save(toAccount);

            // 8. Mark transaction as completed
            transaction.markAsCompleted();
            transactionRepository.save(transaction);

            auditService.logTransactionCompleted(transaction);

            log.info("Transfer completed successfully: {}", transaction.getTransactionReference());

            return TransferResponse.builder()
                .transactionReference(transaction.getTransactionReference())
                .status(transaction.getStatus().name())
                .fromAccountNumber(fromAccount.getAccountNumber())
                .toAccountNumber(toAccount.getAccountNumber())
                .amount(request.getAmount())
                .completedAt(transaction.getCompletedAt())
                .build();

        } catch (Exception e) {
            // 9. Handle failure
            transaction.markAsFailed(e.getMessage());
            transactionRepository.save(transaction);
            auditService.logTransactionFailed(transaction, e);

            log.error("Transfer failed: {}", transaction.getTransactionReference(), e);
            throw e;
        }
    }

    /**
     * Deposit money to account - simpler flow with single lock
     */
    @Transactional(
        isolation = Isolation.READ_COMMITTED,
        timeout = 30,
        rollbackFor = Exception.class
    )
    @CacheEvict(value = "accounts", key = "#accountNumber")
    public TransferResponse deposit(String accountNumber, BigDecimal amount, String description) {
        String lockKey = "account:lock:" + accountNumber;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            if (!lock.tryLock(5, 10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Could not acquire lock for deposit");
            }

            Account account = accountRepository
                .findByAccountNumberWithLock(accountNumber)
                    .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));

            Transaction transaction = Transaction.builder()
                .transactionReference(generateTransactionReference())
                .toAccount(account)
                .transactionType(Transaction.TransactionType.DEPOSIT)
                .amount(amount)
                .currency("USD")
                .status(Transaction.TransactionStatus.PROCESSING)
                .description(description)
                .build();

            account.credit(amount);
            accountRepository.save(account);

            transaction.markAsCompleted();
            transactionRepository.save(transaction);

            return TransferResponse.builder()
                .transactionReference(transaction.getTransactionReference())
                .status(transaction.getStatus().name())
                .toAccountNumber(accountNumber)
                .amount(amount)
                .completedAt(transaction.getCompletedAt())
                .build();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Deposit interrupted", e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void validateTransfer(Account fromAccount, Account toAccount, BigDecimal amount) {
        if (fromAccount.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new IllegalStateException("Source account is not active");
        }
        if (toAccount.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new IllegalStateException("Destination account is not active");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds in source account");
        }
    }

    private String generateTransactionReference() {
        return "TXN-" + System.currentTimeMillis() + "-" + 
               UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
