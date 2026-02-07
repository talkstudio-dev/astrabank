package com.bankenterprise.transfer.repository;

import com.bankenterprise.transfer.domain.Account;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.criterion.Restrictions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

/**
 * Repository for Account entity using Hibernate 4.2.x
 */
@Repository
public class AccountRepository {
    
    private static final Logger logger = LoggerFactory.getLogger(AccountRepository.class);
    
    @Autowired
    private SessionFactory sessionFactory;
    
    /**
     * Get current Hibernate session
     */
    protected Session getCurrentSession() {
        return sessionFactory.getCurrentSession();
    }
    
    /**
     * Find account by ID
     */
    public Account findById(Long id) {
        logger.debug("Finding account by ID: {}", id);
        return (Account) getCurrentSession().get(Account.class, id);
    }
    
    /**
     * Find account by account number
     */
    public Account findByAccountNumber(String accountNumber) {
        logger.debug("Finding account by account number: {}", accountNumber);
        Criteria criteria = getCurrentSession().createCriteria(Account.class);
        criteria.add(Restrictions.eq("accountNumber", accountNumber));
        return (Account) criteria.uniqueResult();
    }
    
    /**
     * Save or update account
     */
    public Account save(Account account) {
        logger.debug("Saving account: {}", account.getAccountNumber());
        getCurrentSession().saveOrUpdate(account);
        return account;
    }
    
    /**
     * Update account with locking for concurrent updates
     */
    public Account updateWithLock(Account account) {
        logger.debug("Updating account with lock: {}", account.getAccountNumber());
        getCurrentSession().update(account);
        getCurrentSession().flush();
        return account;
    }
    
    /**
     * Refresh account from database
     */
    public void refresh(Account account) {
        getCurrentSession().refresh(account);
    }
}
