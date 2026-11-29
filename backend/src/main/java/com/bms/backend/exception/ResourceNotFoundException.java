package com.bms.backend.exception;

public class ResourceNotFoundException extends BankingException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
