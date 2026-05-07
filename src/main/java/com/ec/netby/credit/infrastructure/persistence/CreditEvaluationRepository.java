package com.ec.netby.credit.infrastructure.persistence;

import io.quarkus.hibernate.reactive.panache.PanacheRepository;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Reactive Panache repository
 */
@ApplicationScoped
public class CreditEvaluationRepository implements PanacheRepository<CreditEvaluationEntity> {

    public Uni<CreditEvaluationEntity> findByCedula(String cedula) {
        return find("cedula = ?1 ORDER BY evaluationDate DESC", cedula).firstResult();
    }
}
