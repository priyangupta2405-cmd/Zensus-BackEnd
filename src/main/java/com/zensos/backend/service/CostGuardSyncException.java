package com.zensos.backend.service;

public class CostGuardSyncException extends RuntimeException {
    public CostGuardSyncException(String message) {
        super(message);
    }

    public CostGuardSyncException(String message, Throwable cause) {
        super(message, cause);
    }
}