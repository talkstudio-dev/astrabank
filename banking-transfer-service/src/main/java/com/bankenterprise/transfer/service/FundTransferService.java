package com.bankenterprise.transfer.service;

import com.bankenterprise.transfer.domain.*;
import com.bankenterprise.transfer.dto.NotificationMessage;
import com.bankenterprise.transfer.dto.TransferRequest;
import com.bankenterprise.transfer.dto.TransferResponse;
import com.bankenterprise.transfer.exception.AccountNotFoundException;
import com.bankenterprise.transfer.exception.InsufficientFundsException;
import com.bankenterprise.transfer.exception.TransferException;
import com.bankenterprise.transfer.jms.TransferNotificationProducer;
import com.bankenterprise.transfer.repository.AccountRepository;
import com.bankenterprise.transfer.repository.FundTransferRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for handling fund transfers with transaction management
 */
@Service
@Transactional(readOnly = true)
public class FundTransferService {
    
    private static final Logger logger = LoggerFactory.getLogger(FundTransferService.class);
    
    @Autowired
    private AccountRepository accountRepository;
    
    @Autowired
    private FundTransferRepository transferRepository;
    
    @Autowired
    private TransferNotificationProducer notificationProducer;
    
    /**
     * Initiate a fund transfer
     * Uses SERIALIZABLE isolation to prevent concurrent updates
     */
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.SERIALIZABLE,
        rollbackFor = Exception.class
    )
    public TransferResponse initiateTransfer(TransferRequest request) {
        logger.info("Initiating transfer from {} to {} for amount {} {}", 
            request.getFromAccountNumber(), 
            request.getToAccountNumber(),
            request.getAmount(),
            request.getCurrency());
        
        // Validate transfer request
        validateTransferRequest(request);
        
        // Find accounts
        Account fromAccount = accountRepository.findByAccountNumber(request.getFromAccountNumber());
        if (fromAccount == null) {
            throw new AccountNotFoundException("Source account not found: " + request.getFromAccountNumber());
        }
        
        Account toAccount = accountRepository.findByAccountNumber(request.getToAccountNumber());
        if (toAccount == null) {
            throw new AccountNotFoundException("Destination account not found: " + request.getToAccountNumber());
        }
        
        // Validate accounts
        validateAccounts(fromAccount, toAccount);
        
        // Check sufficient funds
        if (fromAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException(
                String.format("Insufficient funds in account %s. Available: %s, Required: %s",
                    fromAccount.getAccountNumber(),
                    fromAccount.getBalance(),
                    request.getAmount())
            );
        }
        
        // Create transfer record
        FundTransfer transfer = new FundTransfer();
        transfer.setReferenceNumber(generateReferenceNumber());
        transfer.setFromAccount(fromAccount);
        transfer.setToAccount(toAccount);
        transfer.setAmount(request.getAmount());
        transfer.setCurrency(request.getCurrency());
        transfer.setTransferType(request.getTransferType());
        transfer.setDescription(request.getDescription());
        transfer.setInitiatedBy(request.getInitiatedBy());
        transfer.setStatus(TransferStatus.IN_PROGRESS);
        
        try {
            // Debit from source account
            BigDecimal newFromBalance = fromAccount.getBalance().subtract(request.getAmount());
            fromAccount.setBalance(newFromBalance);
            accountRepository.updateWithLock(fromAccount);
            
            logger.info("Debited {} {} from account {}", 
                request.getAmount(), request.getCurrency(), fromAccount.getAccountNumber());
            
            // Credit to destination account
            BigDecimal newToBalance = toAccount.getBalance().add(request.getAmount());
            toAccount.setBalance(newToBalance);
            accountRepository.updateWithLock(toAccount);
            
            logger.info("Credited {} {} to account {}", 
                request.getAmount(), request.getCurrency(), toAccount.getAccountNumber());
            
            // Mark transfer as completed
            transfer.setStatus(TransferStatus.COMPLETED);
            transfer.setCompletedAt(new Date());
            transferRepository.save(transfer);
            
            logger.info("Transfer completed successfully: {}", transfer.getReferenceNumber());
            
            // Send async notification via JMS
            sendNotifications(transfer, fromAccount, toAccount);
            
            return buildTransferResponse(transfer);
            
        } catch (Exception e) {
            logger.error("Transfer failed: {}", e.getMessage(), e);
            
            // Mark transfer as failed
            transfer.setStatus(TransferStatus.FAILED);
            transfer.setFailureReason(e.getMessage());
            transferRepository.save(transfer);
            
            throw new TransferException("Transfer failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Get transfer by reference number
     */
    public TransferResponse getTransferByReference(String referenceNumber) {
        logger.debug("Fetching transfer by reference: {}", referenceNumber);
        
        FundTransfer transfer = transferRepository.findByReferenceNumber(referenceNumber);
        if (transfer == null) {
            throw new TransferException("Transfer not found: " + referenceNumber);
        }
        
        return buildTransferResponse(transfer);
    }
    
    /**
     * Get transfer history for account
     */
    public List<TransferResponse> getTransferHistory(String accountNumber, int limit) {
        logger.debug("Fetching transfer history for account: {}", accountNumber);
        
        List<FundTransfer> transfers = transferRepository.findByAccountNumber(accountNumber, limit);
        
        return transfers.stream()
            .map(this::buildTransferResponse)
            .collect(Collectors.toList());
    }
    
    /**
     * Get pending transfers
     */
    public List<TransferResponse> getPendingTransfers() {
        logger.debug("Fetching pending transfers");
        
        List<FundTransfer> transfers = transferRepository.findByStatus(TransferStatus.PENDING);
        
        return transfers.stream()
            .map(this::buildTransferResponse)
            .collect(Collectors.toList());
    }
    
    /**
     * Validate transfer request
     */
    private void validateTransferRequest(TransferRequest request) {
        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new TransferException("Transfer amount must be greater than zero");
        }
        
        if (request.getFromAccountNumber().equals(request.getToAccountNumber())) {
            throw new TransferException("Cannot transfer to the same account");
        }
    }
    
    /**
     * Validate accounts
     */
    private void validateAccounts(Account fromAccount, Account toAccount) {
        if (fromAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new TransferException("Source account is not active: " + fromAccount.getStatus());
        }
        
        if (toAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new TransferException("Destination account is not active: " + toAccount.getStatus());
        }
    }
    
    /**
     * Generate unique reference number
     */
    private String generateReferenceNumber() {
        return "TXN" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
    
    /**
     * Send notifications via JMS
     */
    private void sendNotifications(FundTransfer transfer, Account fromAccount, Account toAccount) {
        // Send notification to sender
        NotificationMessage senderNotification = new NotificationMessage();
        senderNotification.setReferenceNumber(transfer.getReferenceNumber());
        senderNotification.setFromAccountNumber(fromAccount.getAccountNumber());
        senderNotification.setToAccountNumber(toAccount.getAccountNumber());
        senderNotification.setAmount(transfer.getAmount());
        senderNotification.setCurrency(transfer.getCurrency());
        senderNotification.setStatus(transfer.getStatus());
        senderNotification.setCustomerEmail(fromAccount.getCustomerName() + "@bank.com");
        senderNotification.setCustomerPhone("+1234567890");
        senderNotification.setNotificationType("EMAIL");
        
        notificationProducer.sendNotification(senderNotification);
        
        // Send notification to receiver
        NotificationMessage receiverNotification = new NotificationMessage();
        receiverNotification.setReferenceNumber(transfer.getReferenceNumber());
        receiverNotification.setFromAccountNumber(fromAccount.getAccountNumber());
        receiverNotification.setToAccountNumber(toAccount.getAccountNumber());
        receiverNotification.setAmount(transfer.getAmount());
        receiverNotification.setCurrency(transfer.getCurrency());
        receiverNotification.setStatus(transfer.getStatus());
        receiverNotification.setCustomerEmail(toAccount.getCustomerName() + "@bank.com");
        receiverNotification.setCustomerPhone("+1234567891");
        receiverNotification.setNotificationType("SMS");
        
        notificationProducer.sendNotification(receiverNotification);
    }
    
    /**
     * Build transfer response DTO
     */
    private TransferResponse buildTransferResponse(FundTransfer transfer) {
        TransferResponse response = new TransferResponse();
        response.setTransferId(transfer.getId());
        response.setReferenceNumber(transfer.getReferenceNumber());
        response.setFromAccountNumber(transfer.getFromAccount().getAccountNumber());
        response.setToAccountNumber(transfer.getToAccount().getAccountNumber());
        response.setAmount(transfer.getAmount());
        response.setCurrency(transfer.getCurrency());
        response.setTransferType(transfer.getTransferType());
        response.setStatus(transfer.getStatus());
        response.setDescription(transfer.getDescription());
        response.setInitiatedBy(transfer.getInitiatedBy());
        response.setCreatedAt(transfer.getCreatedAt());
        response.setCompletedAt(transfer.getCompletedAt());
        response.setFailureReason(transfer.getFailureReason());
        return response;
    }
}
