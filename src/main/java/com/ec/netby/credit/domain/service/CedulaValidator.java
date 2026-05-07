package com.ec.netby.credit.domain.service;

import com.ec.netby.credit.domain.exception.InvalidCedulaException;

/**
 * Validator for Ecuadorian cedula (módulo 10)
 * Pure domain logic
 */
public class CedulaValidator {

    private static final int CEDULA_LENGTH = 10;
    private static final int[] COEFFICIENTS = {2, 1, 2, 1, 2, 1, 2, 1, 2};

    public static void validate(String cedula) {
        if (cedula == null || cedula.length() != CEDULA_LENGTH) {
            throw new InvalidCedulaException(cedula);
        }

        if (!cedula.matches("\\d{10}")) {
            throw new InvalidCedulaException(cedula);
        }

        // Province validation (first two digits)
        int province = Integer.parseInt(cedula.substring(0, 2));
        if (province < 1 || province > 24) {
            throw new InvalidCedulaException(cedula);
        }

        // Module 10 validation
        int sum = 0;
        for (int i = 0; i < 9; i++) {
            int digit = Character.getNumericValue(cedula.charAt(i));
            int product = digit * COEFFICIENTS[i];
            if (product >= 10) {
                product -= 9;
            }
            sum += product;
        }

        int verifierDigit = Character.getNumericValue(cedula.charAt(9));
        int calculatedVerifier = (10 - (sum % 10)) % 10;

        if (verifierDigit != calculatedVerifier) {
            throw new InvalidCedulaException(cedula);
        }
    }
}
