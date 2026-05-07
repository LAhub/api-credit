package com.ec.netby.credit.domain.service;

import com.ec.netby.credit.domain.model.CreditEvaluation;
import com.ec.netby.credit.domain.model.RiskData;
import com.ec.netby.credit.domain.port.CreditEvaluationRepositoryPort;
import com.ec.netby.credit.domain.port.RiskServicePort;
import io.smallrye.mutiny.Uni;

/**
 * Core domain service
 * Contains business logic for credit evaluation
 */
public class CreditEvaluationService {

    private final RiskServicePort riskServicePort;
    private final CreditEvaluationRepositoryPort repositoryPort;

    public CreditEvaluationService(
        RiskServicePort riskServicePort,
        CreditEvaluationRepositoryPort repositoryPort
    ) {
        this.riskServicePort = riskServicePort;
        this.repositoryPort = repositoryPort;
    }

    /**
     * Evaluates credit request with reactive orchestration
     */
    public Uni<CreditEvaluation> evaluateCredit(
        String cedula,
        double requestedAmount,
        double salary,
        String correlationId
    ) {
        // 1. Validate cedula
        CedulaValidator.validate(cedula);

        // 2. Validate amounts
        if (requestedAmount <= 0) {
            throw new IllegalArgumentException("Requested amount must be positive");
        }
        if (salary <= 0) {
            throw new IllegalArgumentException("Salary must be positive");
        }

        // 3. Create evaluation entity
        CreditEvaluation evaluation = CreditEvaluation.builder()
            .cedula(cedula)
            .requestedAmount(requestedAmount)
            .salary(salary)
            .correlationId(correlationId)
            .build();

        // 4. Reactive orchestration: get risk data from external service
        return riskServicePort.evaluateRisk(cedula, correlationId)
            .map(riskData -> {
                // 5. Apply business rule
                evaluation.evaluate(riskData.getScore(), riskData.getTotalMonthlyDebt());
                return evaluation;
            })
            // 6. Persist result
            .flatMap(repositoryPort::save);
    }
}
