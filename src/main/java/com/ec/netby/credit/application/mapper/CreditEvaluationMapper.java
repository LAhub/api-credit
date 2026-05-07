package com.ec.netby.credit.application.mapper;

import com.ec.netby.credit.application.dto.CreditEvaluationResponse;
import com.ec.netby.credit.domain.model.CreditEvaluation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper: Domain <-> REST DTO
 * Prevents domain model leakage
 */
@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA_CDI)
public interface CreditEvaluationMapper {

    @Mapping(source = "cedula", target = "cedula")
    @Mapping(source = "requestedAmount", target = "monto")
    @Mapping(source = "salary", target = "salario")
    @Mapping(source = "creditScore", target = "score")
    @Mapping(source = "totalMonthlyDebt", target = "deudaMensualTotal")
    @Mapping(source = "status", target = "estado")
    @Mapping(source = "evaluationDate", target = "fecha")
    CreditEvaluationResponse toResponse(CreditEvaluation evaluation);
}
