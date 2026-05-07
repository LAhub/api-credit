package com.ec.netby.credit.infrastructure.persistence;

import com.ec.netby.credit.domain.model.CreditEvaluation;
import org.mapstruct.*;

/**
 * Mapper: Domain <-> Entity
 * Prevents entity leakage into domain
 */
@Mapper(
    componentModel = MappingConstants.ComponentModel.JAKARTA_CDI,
    injectionStrategy = InjectionStrategy.CONSTRUCTOR
)
public interface CreditEvaluationEntityMapper {

    @Mapping(source = "id", target = "id")
    @Mapping(source = "cedula", target = "cedula")
    @Mapping(source = "requestedAmount", target = "requestedAmount")
    @Mapping(source = "salary", target = "salary")
    @Mapping(source = "creditScore", target = "creditScore")
    @Mapping(source = "totalMonthlyDebt", target = "totalMonthlyDebt")
    @Mapping(source = "status", target = "status")
    @Mapping(source = "evaluationDate", target = "evaluationDate")
    @Mapping(source = "correlationId", target = "correlationId")
    CreditEvaluationEntity toEntity(CreditEvaluation domain);

    @Mapping(source = "id", target = "id")
    @Mapping(source = "cedula", target = "cedula")
    @Mapping(source = "requestedAmount", target = "requestedAmount")
    @Mapping(source = "salary", target = "salary")
    @Mapping(source = "creditScore", target = "creditScore")
    @Mapping(source = "totalMonthlyDebt", target = "totalMonthlyDebt")
    @Mapping(source = "status", target = "status")
    @Mapping(source = "evaluationDate", target = "evaluationDate")
    @Mapping(source = "correlationId", target = "correlationId")
    CreditEvaluation toDomain(CreditEvaluationEntity entity);
}
