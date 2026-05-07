package com.ec.netby.credit.application.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/**
 * REST API Response DTO
 * Separated from domain model
 */
public class CreditEvaluationResponse {

    public String cedula;
    public double monto;
    public double salario;
    public int score;
    public double deudaMensualTotal;
    public String estado;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    public LocalDateTime fecha;

    public CreditEvaluationResponse() {}

    public CreditEvaluationResponse(
        String cedula,
        double monto,
        double salario,
        int score,
        double deudaMensualTotal,
        String estado,
        LocalDateTime fecha
    ) {
        this.cedula = cedula;
        this.monto = monto;
        this.salario = salario;
        this.score = score;
        this.deudaMensualTotal = deudaMensualTotal;
        this.estado = estado;
        this.fecha = fecha;
    }
}
