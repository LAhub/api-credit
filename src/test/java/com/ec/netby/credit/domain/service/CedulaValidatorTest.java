package com.ec.netby.credit.domain.service;

import com.ec.netby.credit.domain.exception.InvalidCedulaException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CedulaValidatorTest {

    @Test
    void shouldValidateCorrectCedula() {
        assertDoesNotThrow(() -> CedulaValidator.validate("0102030405"));
    }

    @Test
    void shouldRejectInvalidLength() {
        assertThrows(InvalidCedulaException.class,
            () -> CedulaValidator.validate("123"));
    }

    @Test
    void shouldRejectInvalidChecksum() {
        assertThrows(InvalidCedulaException.class,
            () -> CedulaValidator.validate("0102030406"));
    }

    @Test
    void shouldRejectInvalidProvince() {
        assertThrows(InvalidCedulaException.class,
            () -> CedulaValidator.validate("2502030405"));
    }

    @Test
    void shouldRejectNonNumeric() {
        assertThrows(InvalidCedulaException.class,
            () -> CedulaValidator.validate("010203040A"));
    }
}
