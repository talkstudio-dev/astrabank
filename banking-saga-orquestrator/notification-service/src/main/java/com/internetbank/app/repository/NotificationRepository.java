package com.internetbank.app.repository;

import com.internetbank.app.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification,Long> {
    Optional<Notification> findByTransactionId(String transactionId);
    List<Notification> findByRecipient(String recipient);
}
