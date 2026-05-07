package com.ec.netby.credit.infrastructure.config;

import com.ec.netby.credit.domain.port.CreditEvaluationRepositoryPort;
import com.ec.netby.credit.domain.port.RiskServicePort;
import com.ec.netby.credit.domain.service.CreditEvaluationService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/**
 * CDI configuration for hexagonal architecture
 * Wires domain services with infrastructure adapters
 */
@ApplicationScoped
public class DomainConfig {

    @Produces
    @ApplicationScoped
    public CreditEvaluationService creditEvaluationService(
        RiskServicePort riskServicePort,
        CreditEvaluationRepositoryPort repositoryPort
    ) {
        return new CreditEvaluationService(riskServicePort, repositoryPort);
    }
}
