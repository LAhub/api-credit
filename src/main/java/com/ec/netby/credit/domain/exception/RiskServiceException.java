package com.ec.netby.credit.domain.exception;

public class RiskServiceException extends DomainException {
    public RiskServiceException(String message) {
        super(message, "RISK_SERVICE_ERROR");
    }

    public RiskServiceException(String message, Throwable cause) {
        super(message, "RISK_SERVICE_ERROR", cause);
    }
}
