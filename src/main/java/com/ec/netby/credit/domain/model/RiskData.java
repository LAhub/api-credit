package com.ec.netby.credit.domain.model;

import java.util.List;
import java.util.Objects;

/**
 * Value object representing risk assessment data
 */
public class RiskData {
    private final int score;
    private final List<Debt> debts;
    private final String correlationId;

    public RiskData(int score, List<Debt> debts, String correlationId) {
        this.score = score;
        this.debts = List.copyOf(debts); // Immutable
        this.correlationId = correlationId;
    }

    public int getScore() { return score; }
    public List<Debt> getDebts() { return debts; }
    public String getCorrelationId() { return correlationId; }

    public double getTotalMonthlyDebt() {
        return debts.stream()
            .mapToDouble(Debt::monthlyPayment)
            .sum();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RiskData riskData = (RiskData) o;
        return score == riskData.score &&
               Objects.equals(debts, riskData.debts) &&
               Objects.equals(correlationId, riskData.correlationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(score, debts, correlationId);
    }
}
