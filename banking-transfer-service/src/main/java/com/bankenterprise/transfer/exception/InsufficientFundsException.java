package com.bankenterprise.transfer.exception;

/**
 * Exception thrown when account has insufficient funds for transfer
 */
public class InsufficientFundsException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    public InsufficientFundsException(String message) {
        super(message);
    }
    
    public InsufficientFundsException(String message, Throwable cause) {
        super(message, cause);
    }
}
