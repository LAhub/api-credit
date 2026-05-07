package com.ec.netby.credit.domain.exception;

public class InvalidCedulaException extends DomainException {
    public InvalidCedulaException(String cedula) {
        super("Invalid cedula: " + cedula, "INVALID_CEDULA");
    }
}
