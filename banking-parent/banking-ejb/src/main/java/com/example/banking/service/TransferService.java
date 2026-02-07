package com.example.banking.service;

import com.example.banking.exception.BankingNotFoundException;
import com.example.banking.exception.InsufficientFundsException;
import com.example.banking.exception.InvalidTransferException;
import com.example.banking.jms.TransferAuditMessage;
import com.example.banking.model.Account;
import com.example.banking.model.Transfer;
import com.example.banking.model.TransferStatus;

import javax.annotation.Resource;
import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.jms.JMSContext;
import javax.jms.Queue;
import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import javax.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Stateless
public class TransferService {


    @PersistenceContext(unitName = "bankingPU")
    private EntityManager entityManager;

    @Inject
    private JMSContext jmsContext;

    @Resource(lookup = "java:/jms/queue/TransferAuditQueue")
    private Queue auditQueue;

    public Transfer transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        if (fromAccountId == null || toAccountId == null || amount == null) {
            throw new InvalidTransferException("Missing transfer parameters");
        }
        if (fromAccountId.equals(toAccountId)) {
            throw new InvalidTransferException("Cannot transfer to the same account");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransferException("Transfer amount must be greater than zero");
        }

        Account fromAccount = entityManager.find(Account.class, fromAccountId, LockModeType.PESSIMISTIC_WRITE);
        if (fromAccount == null) {
            throw new BankingNotFoundException("From account not found: " + fromAccountId);
        }
        Account toAccount = entityManager.find(Account.class, toAccountId, LockModeType.PESSIMISTIC_WRITE);
        if (toAccount == null) {
            throw new BankingNotFoundException("To account not found: " + toAccountId);
        }

        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds for account: " + fromAccountId);
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(amount));
        toAccount.setBalance(toAccount.getBalance().add(amount));

        Transfer transfer = new Transfer();
        transfer.setFromAccount(fromAccount);
        transfer.setToAccount(toAccount);
        transfer.setAmount(amount);
        transfer.setStatus(TransferStatus.COMPLETED);
        transfer.setCreatedAt(new Date());
        entityManager.persist(transfer);

        TransferAuditMessage auditMessage = new TransferAuditMessage(
                transfer.getId(),
                fromAccount.getId(),
                toAccount.getId(),
                transfer.getAmount(),
                transfer.getCreatedAt()
        );

        jmsContext.createProducer().send(auditQueue, auditMessage);

        return transfer;
    }

    public Transfer find(Long id) {
        Transfer transfer = entityManager.find(Transfer.class, id);
        if (transfer == null) {
            throw new BankingNotFoundException("Transfer not found: " + id);
        }
        return transfer;
    }

    public List<Transfer> listByAccount(Long accountId) {
        return entityManager.createQuery(
                        "select t from Transfer t where t.fromAccount.id = :accountId or t.toAccount.id = :accountId order by t.id",
                        Transfer.class)
                .setParameter("accountId", accountId)
                .getResultList();
    }
}
