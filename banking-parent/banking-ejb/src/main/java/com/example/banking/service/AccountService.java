package com.example.banking.service;

import com.example.banking.exception.BankingNotFoundException;
import com.example.banking.model.Account;
import com.example.banking.model.User;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.List;

@Stateless
public class AccountService {


    @PersistenceContext(unitName = "bankingPU")
    private EntityManager entityManager;

    public Account create(Long userId, BigDecimal initialBalance, String currency) {
        User user = entityManager.find(User.class, userId);
        if (user == null) {
            throw new BankingNotFoundException("User not found: " + userId);
        }
        Account account = new Account();
        account.setUser(user);
        account.setBalance(initialBalance == null ? BigDecimal.ZERO : initialBalance);
        if (currency != null && !currency.trim().isEmpty()) {
            account.setCurrency(currency.toUpperCase());
        }
        entityManager.persist(account);
        return account;
    }

    public Account find(Long id) {
        Account account = entityManager.find(Account.class, id);
        if (account == null) {
            throw new BankingNotFoundException("Account not found: " + id);
        }
        return account;
    }

    public List<Account> listByUser(Long userId) {
        return entityManager.createQuery("select a from Account a where a.user.id = :userId order by a.id", Account.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    public Account update(Long id, String currency) {
        Account account = find(id);
        if (currency != null && !currency.trim().isEmpty()) {
            account.setCurrency(currency.toUpperCase());
        }
        return account;
    }

    public void delete(Long id) {
        Account account = find(id);
        entityManager.remove(account);
    }
}
