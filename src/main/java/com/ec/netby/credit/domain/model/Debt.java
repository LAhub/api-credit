package com.ec.netby.credit.domain.model;

/**
 * Value object representing a debt
 */
public record Debt(
    double amount,
    double monthlyPayment,
    String creditor
) {
    public Debt {
        if (amount < 0) throw new IllegalArgumentException("Amount cannot be negative");
        if (monthlyPayment < 0) throw new IllegalArgumentException("Monthly payment cannot be negative");
    }
}
