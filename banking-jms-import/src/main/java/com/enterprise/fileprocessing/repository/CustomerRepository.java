package com.enterprise.fileprocessing.repository;

import com.enterprise.fileprocessing.domain.Customer;
import com.enterprise.fileprocessing.domain.Customer.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    
    Optional<Customer> findByCustomerId(String customerId);
    
    Optional<Customer> findByEmail(String email);
    
    boolean existsByCustomerId(String customerId);
    
    boolean existsByEmail(String email);
    
    Page<Customer> findByStatus(CustomerStatus status, Pageable pageable);
    
    @Query("SELECT c FROM Customer c WHERE c.status = :status ORDER BY c.createdAt DESC")
    List<Customer> findActiveCustomersForExport(CustomerStatus status);
    
    Long countByStatus(CustomerStatus status);
}
