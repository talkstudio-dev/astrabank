package com.astrabank.repository;


import com.astrabank.model.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    /**
     * Find account by account number with cacheable hint
     */
    @QueryHints(@QueryHint(name = "org.hibernate.cacheable", value = "true"))
    Optional<Account> findByAccountNumber(String accountNumber);

    /**
     * Pessimistic write lock - for critical balance updates
     * Prevents phantom reads and ensures exclusive access
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountNumber = :accountNumber")
    Optional<Account> findByAccountNumberWithLock(@Param("accountNumber") String accountNumber);

    /**
     * Pessimistic read lock - for reading during concurrent updates
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdWithReadLock(@Param("id") Long id);

    /**
     * Fetch account with customer in single query to avoid N+1
     */
    @Query("SELECT a FROM Account a LEFT JOIN FETCH a.customer WHERE a.accountNumber = :accountNumber")
    @QueryHints(@QueryHint(name = "org.hibernate.cacheable", value = "true"))
    Optional<Account> findByAccountNumberWithCustomer(@Param("accountNumber") String accountNumber);

    /**
     * Check if account exists - efficient for validation
     */
    boolean existsByAccountNumber(String accountNumber);
}
