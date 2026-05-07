package com.ec.netby.credit.infrastructure.persistence;

import com.ec.netby.credit.domain.model.EvaluationStatus;
import io.quarkus.hibernate.reactive.panache.PanacheEntity;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Panache entity for persistence
 * Infrastructure layer - separated from domain
 */
@Entity
@Table(name = "credit_evaluations", indexes = {
    @Index(name = "idx_cedula", columnList = "cedula"),
    @Index(name = "idx_evaluation_date", columnList = "evaluation_date")
})
public class CreditEvaluationEntity extends PanacheEntity {

    @Column(nullable = false, length = 10)
    public String cedula;

    @Column(name = "requested_amount", nullable = false)
    public double requestedAmount;

    @Column(nullable = false)
    public double salary;

    @Column(name = "credit_score")
    public int creditScore;

    @Column(name = "total_monthly_debt")
    public double totalMonthlyDebt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public EvaluationStatus status;

    @Column(name = "evaluation_date", nullable = false)
    public LocalDateTime evaluationDate;

    @Column(name = "correlation_id", length = 64)
    public String correlationId;

    @PrePersist
    public void prePersist() {
        if (evaluationDate == null) {
            evaluationDate = LocalDateTime.now();
        }
    }
}
