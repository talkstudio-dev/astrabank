package com.astrabank.repository;


import com.astrabank.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @QueryHints(@QueryHint(name = "org.hibernate.cacheable", value = "true"))
    Optional<Customer> findByCustomerCode(String customerCode);

    @QueryHints(@QueryHint(name = "org.hibernate.cacheable", value = "true"))
    Optional<Customer> findByEmail(String email);

    /**
     * Fetch customer with accounts to avoid N+1
     */
    @Query("SELECT c FROM Customer c LEFT JOIN FETCH c.accounts WHERE c.customerCode = :customerCode")
    Optional<Customer> findByCustomerCodeWithAccounts(@Param("customerCode") String customerCode);

    boolean existsByEmail(String email);
}
