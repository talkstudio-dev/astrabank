package com.bankenterprise.transfer.domain;

/**
 * Transfer Type Enumeration
 */
public enum TransferType {
    INTERNAL,      // Within same bank
    DOMESTIC,      // To different bank in same country
    INTERNATIONAL, // Cross-border transfer
    WIRE          // Wire transfer
}
