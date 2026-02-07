package com.bankenterprise.transfer.repository;

import com.bankenterprise.transfer.domain.FundTransfer;
import com.bankenterprise.transfer.domain.TransferStatus;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for FundTransfer entity using Hibernate 4.2.x
 */
@Repository
public class FundTransferRepository {
    
    private static final Logger logger = LoggerFactory.getLogger(FundTransferRepository.class);
    
    @Autowired
    private SessionFactory sessionFactory;
    
    /**
     * Get current Hibernate session
     */
    protected Session getCurrentSession() {
        return sessionFactory.getCurrentSession();
    }
    
    /**
     * Find transfer by ID
     */
    public FundTransfer findById(Long id) {
        logger.debug("Finding transfer by ID: {}", id);
        return (FundTransfer) getCurrentSession().get(FundTransfer.class, id);
    }
    
    /**
     * Find transfer by reference number
     */
    public FundTransfer findByReferenceNumber(String referenceNumber) {
        logger.debug("Finding transfer by reference number: {}", referenceNumber);
        Criteria criteria = getCurrentSession().createCriteria(FundTransfer.class);
        criteria.add(Restrictions.eq("referenceNumber", referenceNumber));
        return (FundTransfer) criteria.uniqueResult();
    }
    
    /**
     * Find transfers by status
     */
    @SuppressWarnings("unchecked")
    public List<FundTransfer> findByStatus(TransferStatus status) {
        logger.debug("Finding transfers by status: {}", status);
        Criteria criteria = getCurrentSession().createCriteria(FundTransfer.class);
        criteria.add(Restrictions.eq("status", status));
        criteria.addOrder(Order.desc("createdAt"));
        return criteria.list();
    }
    
    /**
     * Find transfers by account number
     */
    @SuppressWarnings("unchecked")
    public List<FundTransfer> findByAccountNumber(String accountNumber, int maxResults) {
        logger.debug("Finding transfers for account: {}", accountNumber);
        Criteria criteria = getCurrentSession().createCriteria(FundTransfer.class);
        criteria.createAlias("fromAccount", "from");
        criteria.createAlias("toAccount", "to");
        criteria.add(Restrictions.or(
            Restrictions.eq("from.accountNumber", accountNumber),
            Restrictions.eq("to.accountNumber", accountNumber)
        ));
        criteria.addOrder(Order.desc("createdAt"));
        criteria.setMaxResults(maxResults);
        return criteria.list();
    }
    
    /**
     * Save or update transfer
     */
    public FundTransfer save(FundTransfer transfer) {
        logger.debug("Saving transfer: {}", transfer.getReferenceNumber());
        getCurrentSession().saveOrUpdate(transfer);
        return transfer;
    }
    
    /**
     * Update transfer
     */
    public FundTransfer update(FundTransfer transfer) {
        logger.debug("Updating transfer: {}", transfer.getReferenceNumber());
        getCurrentSession().update(transfer);
        getCurrentSession().flush();
        return transfer;
    }
}
