package com.ec.netby.credit.infrastructure.adapter;

import com.ec.netby.credit.domain.model.CreditEvaluation;
import com.ec.netby.credit.domain.port.CreditEvaluationRepositoryPort;
import com.ec.netby.credit.infrastructure.persistence.CreditEvaluationEntity;
import com.ec.netby.credit.infrastructure.persistence.CreditEvaluationEntityMapper;
import com.ec.netby.credit.infrastructure.persistence.CreditEvaluationRepository;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Adapter implementation of repository port
 * Hexagonal Architecture - Infrastructure layer
 */
@ApplicationScoped
public class CreditEvaluationRepositoryAdapter implements CreditEvaluationRepositoryPort {

    private final CreditEvaluationRepository repository;
    private final CreditEvaluationEntityMapper mapper;

    public CreditEvaluationRepositoryAdapter(
        CreditEvaluationRepository repository,
        CreditEvaluationEntityMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @WithTransaction
    public Uni<CreditEvaluation> save(CreditEvaluation evaluation) {
        CreditEvaluationEntity entity = mapper.toEntity(evaluation);
        return repository.persist(entity)
            .map(mapper::toDomain);
    }

    @Override
    public Uni<CreditEvaluation> findByCedula(String cedula) {
        return repository.findByCedula(cedula)
            .onItem().ifNotNull().transform(mapper::toDomain);
    }
}
