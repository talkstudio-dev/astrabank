package com.bankenterprise.transfer.exception;

/**
 * Exception thrown when account is not found
 */
public class AccountNotFoundException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    public AccountNotFoundException(String message) {
        super(message);
    }
    
    public AccountNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
