package com.internetbank.app.service;

import com.internetbank.app.dto.DebitRequest;
import com.internetbank.app.dto.DebitResponse;
import com.internetbank.app.model.Account;
import com.internetbank.app.model.AccountTransaction;
import com.internetbank.app.repository.AccountRepository;
import com.internetbank.app.repository.AccountTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountTransactionRepository transactionRepository;

    public DebitResponse debitAccount(DebitRequest request) {

        Optional<Account> accountOpt = accountRepository.findByAccountNumber(request.getAccountNumber());


        //trow exceptiopn
        if (!accountOpt.isPresent()) {
            return new DebitResponse(false, "Account not found", request.getTransactionId());
        }

        Account account = accountOpt.get();


        //trow exceptiopn
        if (account.getBalance().compareTo(request.getAmount()) < 0) {
            return new DebitResponse(false, "Insufficient funds", request.getTransactionId());
        }

        // Reserve funds - create pending transaction
        account.setBalance(account.getBalance().subtract(request.getAmount()));
        accountRepository.save(account);

        AccountTransaction transaction = new AccountTransaction();
        transaction.setTransactionId(request.getTransactionId());
        transaction.setAccountId(account.getId());
        transaction.setAmount(request.getAmount());
        transaction.setType("DEBIT");
        transaction.setStatus("PENDING");
        transaction.setCreatedAt(LocalDateTime.now());
        transactionRepository.save(transaction);

        return new DebitResponse(true, "Debit successful", request.getTransactionId());
    }

    public boolean confirmTransaction(String transactionId) {
        Optional<AccountTransaction> txnOpt = transactionRepository
                .findByTransactionId(transactionId);

        if (txnOpt.isPresent()) {
            AccountTransaction txn = txnOpt.get();
            txn.setStatus("COMPLETED");
            transactionRepository.save(txn);
            return true;
        }
        return false;
    }

    public boolean compensateTransaction(String transactionId) {
        Optional<AccountTransaction> txnOpt = transactionRepository
                .findByTransactionId(transactionId);

        if (txnOpt.isPresent()) {
            AccountTransaction txn = txnOpt.get();

            // Refund the amount
            Optional<Account> accountOpt = accountRepository.findById(txn.getAccountId());
            if (accountOpt.isPresent()) {
                Account account = accountOpt.get();
                account.setBalance(account.getBalance().add(txn.getAmount()));
                accountRepository.save(account);

                txn.setStatus("CANCELLED");
                transactionRepository.save(txn);
                return true;
            }
        }
        return false;
    }
}
