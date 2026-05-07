package com.ec.netby.credit.infrastructure.rest;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.*;

@QuarkusTest
class CreditEvaluationResourceTest {

    @Test
    void shouldEvaluateCreditSuccessfully() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "cedula": "0102030405",
                    "monto": 5000.0,
                    "salario": 2000.0
                }
                """)
        .when()
            .post("/api/v1/credit-evaluations")
        .then()
            .statusCode(201)
            .body("cedula", equalTo("0102030405"))
            .body("estado", notNullValue())
            .header("X-Correlation-Id", notNullValue());
    }

    @Test
    void shouldRejectInvalidCedula() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "cedula": "1234567890",
                    "monto": 5000.0,
                    "salario": 2000.0
                }
                """)
        .when()
            .post("/api/v1/credit-evaluations")
        .then()
            .statusCode(400)
            .contentType("application/problem+json")
            .body("title", equalTo("Invalid Cedula"));
    }
}
