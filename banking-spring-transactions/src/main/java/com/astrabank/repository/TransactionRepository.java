package com.astrabank.repository;


import com.astrabank.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Find by transaction reference with caching
     */
    @QueryHints(@QueryHint(name = "org.hibernate.cacheable", value = "true"))
    Optional<Transaction> findByTransactionReference(String transactionReference);

    /**
     * Check for duplicate transaction using idempotency key
     */
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    /**
     * Find transactions for an account with pagination
     * Uses index on from_account_id
     */
    @Query("SELECT t FROM Transaction t WHERE t.fromAccount.id = :accountId ORDER BY t.createdAt DESC")
    Page<Transaction> findByFromAccountId(@Param("accountId") Long accountId, Pageable pageable);

    /**
     * Find transactions by date range - useful for reporting
     */
    @Query("SELECT t FROM Transaction t WHERE t.createdAt BETWEEN :startDate AND :endDate")
    Page<Transaction> findByDateRange(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        Pageable pageable
    );

    /**
     * Count pending transactions for monitoring
     */
    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.status = 'PENDING'")
    long countPendingTransactions();
}
