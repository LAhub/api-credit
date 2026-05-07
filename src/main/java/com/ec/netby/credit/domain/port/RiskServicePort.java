package com.ec.netby.credit.domain.port;

import com.ec.netby.credit.domain.model.RiskData;
import io.smallrye.mutiny.Uni;

/**
 * Output port for risk evaluation service
 * Framework-agnostic interface
 */
public interface RiskServicePort {
    Uni<RiskData> evaluateRisk(String cedula, String correlationId);
}
