package com.ec.netby.credit.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Core domain entity - Credit Evaluation
 * Pure Java, no framework dependencies
 */
public class CreditEvaluation {

    private Long id;
    private final String cedula;
    private final double requestedAmount;
    private final double salary;
    private int creditScore;
    private double totalMonthlyDebt;
    private EvaluationStatus status;
    private final LocalDateTime evaluationDate;
    private String correlationId;

    private CreditEvaluation(Builder builder) {
        this.id = builder.id;
        this.cedula = builder.cedula;
        this.requestedAmount = builder.requestedAmount;
        this.salary = builder.salary;
        this.creditScore = builder.creditScore;
        this.totalMonthlyDebt = builder.totalMonthlyDebt;
        this.status = builder.status;
        this.evaluationDate = builder.evaluationDate != null ? builder.evaluationDate : LocalDateTime.now();
        this.correlationId = builder.correlationId;
    }

    public void evaluate(int score, double monthlyDebt) {
        this.creditScore = score;
        this.totalMonthlyDebt = monthlyDebt;

        // Business rule: Approved if score > 70 AND debt capacity is OK
        boolean scoreApproved = score > 70;
        boolean debtCapacityOk = (monthlyDebt + requestedAmount) < (salary * 0.40);

        this.status = (scoreApproved && debtCapacityOk)
            ? EvaluationStatus.APPROVED
            : EvaluationStatus.REJECTED;
    }

    // Getters
    public Long getId() { return id; }
    public String getCedula() { return cedula; }
    public double getRequestedAmount() { return requestedAmount; }
    public double getSalary() { return salary; }
    public int getCreditScore() { return creditScore; }
    public double getTotalMonthlyDebt() { return totalMonthlyDebt; }
    public EvaluationStatus getStatus() { return status; }
    public LocalDateTime getEvaluationDate() { return evaluationDate; }
    public String getCorrelationId() { return correlationId; }

    public void setId(Long id) { this.id = id; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CreditEvaluation that = (CreditEvaluation) o;
        return Objects.equals(cedula, that.cedula) &&
               Objects.equals(evaluationDate, that.evaluationDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cedula, evaluationDate);
    }

    // Builder pattern
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String cedula;
        private double requestedAmount;
        private double salary;
        private int creditScore;
        private double totalMonthlyDebt;
        private EvaluationStatus status = EvaluationStatus.PENDING;
        private LocalDateTime evaluationDate;
        private String correlationId;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder cedula(String cedula) {
            this.cedula = cedula;
            return this;
        }

        public Builder requestedAmount(double requestedAmount) {
            this.requestedAmount = requestedAmount;
            return this;
        }

        public Builder salary(double salary) {
            this.salary = salary;
            return this;
        }

        public Builder creditScore(int creditScore) {
            this.creditScore = creditScore;
            return this;
        }

        public Builder totalMonthlyDebt(double totalMonthlyDebt) {
            this.totalMonthlyDebt = totalMonthlyDebt;
            return this;
        }

        public Builder status(EvaluationStatus status) {
            this.status = status;
            return this;
        }

        public Builder evaluationDate(LocalDateTime evaluationDate) {
            this.evaluationDate = evaluationDate;
            return this;
        }

        public Builder correlationId(String correlationId) {
            this.correlationId = correlationId;
            return this;
        }

        public CreditEvaluation build() {
            Objects.requireNonNull(cedula, "Cedula cannot be null");
            if (requestedAmount <= 0) throw new IllegalArgumentException("Amount must be positive");
            if (salary <= 0) throw new IllegalArgumentException("Salary must be positive");
            return new CreditEvaluation(this);
        }
    }
}
