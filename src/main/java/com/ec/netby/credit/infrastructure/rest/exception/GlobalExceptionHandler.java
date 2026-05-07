package com.ec.netby.credit.infrastructure.rest.exception;

import com.ec.netby.credit.domain.exception.DomainException;
import com.ec.netby.credit.domain.exception.InvalidCedulaException;
import com.ec.netby.credit.domain.exception.RiskServiceException;
import io.opentelemetry.api.trace.Span;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * Global exception handler with RFC 7807 Problem Details
 */
@Provider
public class GlobalExceptionHandler implements ExceptionMapper<Exception> {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionHandler.class);

    @Context
    UriInfo uriInfo;

    @Override
    public Response toResponse(Exception exception) {
        String correlationId = Span.current().getSpanContext().getTraceId();
        String instance = uriInfo != null ? uriInfo.getPath() : "unknown";

        LOG.error("Exception occurred", exception);

        if (exception instanceof InvalidCedulaException) {
            return handleInvalidCedula((InvalidCedulaException) exception, instance, correlationId);
        }

        if (exception instanceof RiskServiceException) {
            return handleRiskServiceException((RiskServiceException) exception, instance, correlationId);
        }

        if (exception instanceof ConstraintViolationException) {
            return handleValidationException((ConstraintViolationException) exception, instance, correlationId);
        }

        if (exception instanceof DomainException) {
            return handleDomainException((DomainException) exception, instance, correlationId);
        }

        if (exception instanceof IllegalArgumentException) {
            return handleIllegalArgument((IllegalArgumentException) exception, instance, correlationId);
        }

        return handleGenericException(exception, instance, correlationId);
    }

    private Response handleInvalidCedula(InvalidCedulaException ex, String instance, String correlationId) {
        ProblemDetail problem = ProblemDetail.builder()
            .type("https://api.netby.com/problems/invalid-cedula")
            .title("Invalid Cedula")
            .status(400)
            .detail(ex.getMessage())
            .instance(instance)
            .correlationId(correlationId)
            .addError("errorCode", ex.getErrorCode())
            .build();

        return Response.status(400)
            .entity(problem)
            .header("Content-Type", "application/problem+json")
            .build();
    }

    private Response handleRiskServiceException(RiskServiceException ex, String instance, String correlationId) {
        ProblemDetail problem = ProblemDetail.builder()
            .type("https://api.netby.com/problems/external-service-error")
            .title("External Service Error")
            .status(503)
            .detail("Risk evaluation service is temporarily unavailable")
            .instance(instance)
            .correlationId(correlationId)
            .addError("errorCode", ex.getErrorCode())
            .build();

        return Response.status(503)
            .entity(problem)
            .header("Content-Type", "application/problem+json")
            .build();
    }

    private Response handleValidationException(ConstraintViolationException ex, String instance, String correlationId) {
        Map<String, Object> violations = new HashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            violations.put(violation.getPropertyPath().toString(), violation.getMessage());
        }

        ProblemDetail problem = ProblemDetail.builder()
            .type("https://api.netby.com/problems/validation-error")
            .title("Validation Error")
            .status(400)
            .detail("Request validation failed")
            .instance(instance)
            .correlationId(correlationId)
            .errors(violations)
            .build();

        return Response.status(400)
            .entity(problem)
            .header("Content-Type", "application/problem+json")
            .build();
    }

    private Response handleDomainException(DomainException ex, String instance, String correlationId) {
        ProblemDetail problem = ProblemDetail.builder()
            .type("https://api.netby.com/problems/domain-error")
            .title("Business Rule Violation")
            .status(422)
            .detail(ex.getMessage())
            .instance(instance)
            .correlationId(correlationId)
            .addError("errorCode", ex.getErrorCode())
            .build();

        return Response.status(422)
            .entity(problem)
            .header("Content-Type", "application/problem+json")
            .build();
    }

    private Response handleIllegalArgument(IllegalArgumentException ex, String instance, String correlationId) {
        ProblemDetail problem = ProblemDetail.builder()
            .type("https://api.netby.com/problems/invalid-argument")
            .title("Invalid Argument")
            .status(400)
            .detail(ex.getMessage())
            .instance(instance)
            .correlationId(correlationId)
            .build();

        return Response.status(400)
            .entity(problem)
            .header("Content-Type", "application/problem+json")
            .build();
    }

    private Response handleGenericException(Exception ex, String instance, String correlationId) {
        ProblemDetail problem = ProblemDetail.builder()
            .type("https://api.netby.com/problems/internal-error")
            .title("Internal Server Error")
            .status(500)
            .detail("An unexpected error occurred")
            .instance(instance)
            .correlationId(correlationId)
            .build();

        return Response.status(500)
            .entity(problem)
            .header("Content-Type", "application/problem+json")
            .build();
    }
}
