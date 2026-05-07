package com.ec.netby.credit.domain.port;

import com.ec.netby.credit.domain.model.CreditEvaluation;
import io.smallrye.mutiny.Uni;

/**
 * Output port for persistence
 * Framework-agnostic interface
 */
public interface CreditEvaluationRepositoryPort {
    Uni<CreditEvaluation> save(CreditEvaluation evaluation);
    Uni<CreditEvaluation> findByCedula(String cedula);
}
