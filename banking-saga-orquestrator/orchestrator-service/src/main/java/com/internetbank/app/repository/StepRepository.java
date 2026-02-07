package com.internetbank.app.repository;

import com.internetbank.app.model.Step;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StepRepository extends JpaRepository<Step,Long> {
    List<Step> findByTransactionIdOrderByExecutedAtDesc(String transactionId);
}