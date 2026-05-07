package com.ec.netby.credit.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * REST API Request DTO
 * Separated from domain model
 */
public class CreditEvaluationRequest {

    @NotBlank(message = "Cedula is required")
    public String cedula;

    @Positive(message = "Amount must be positive")
    public double monto;

    @Positive(message = "Salary must be positive")
    public double salario;

    public CreditEvaluationRequest() {}

    public CreditEvaluationRequest(String cedula, double monto, double salario) {
        this.cedula = cedula;
        this.monto = monto;
        this.salario = salario;
    }
}
