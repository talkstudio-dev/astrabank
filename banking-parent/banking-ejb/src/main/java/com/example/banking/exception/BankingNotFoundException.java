package com.example.banking.exception;

public class BankingNotFoundException extends RuntimeException {
    public BankingNotFoundException(String message) {
        super(message);
    }
}
