package com.ec.netby.credit.infrastructure.rest;

import com.ec.netby.credit.application.dto.CreditEvaluationRequest;
import com.ec.netby.credit.application.dto.CreditEvaluationResponse;
import com.ec.netby.credit.application.mapper.CreditEvaluationMapper;
import com.ec.netby.credit.domain.service.CreditEvaluationService;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.logging.Logger;

import java.util.UUID;

/**
 * REST API Resource for Credit Evaluation
 * Includes correlation ID propagation and observability
 */
@Path("/v1/credit-evaluations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Credit Evaluation", description = "Credit evaluation operations")
public class CreditEvaluationResource {

    private static final Logger LOG = Logger.getLogger(CreditEvaluationResource.class);
    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @Inject
    CreditEvaluationService creditEvaluationService;

    @Inject
    CreditEvaluationMapper mapper;

    @Inject
    Tracer tracer;

    @POST
    @Operation(summary = "Evaluate credit request", description = "Evaluates a credit request and returns approval status")
    @APIResponses({
        @APIResponse(
            responseCode = "201",
            description = "Credit evaluation completed",
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = CreditEvaluationResponse.class)
            ),
            headers = @Header(name = CORRELATION_ID_HEADER, description = "Correlation ID for tracing")
        ),
        @APIResponse(
            responseCode = "400",
            description = "Invalid request",
            content = @Content(mediaType = "application/problem+json")
        ),
        @APIResponse(
            responseCode = "503",
            description = "Service unavailable",
            content = @Content(mediaType = "application/problem+json")
        )
    })
    public Uni<Response> evaluateCredit(
        @Valid CreditEvaluationRequest request,
        @Context HttpHeaders headers
    ) {
        // Extract or generate correlation ID
        String correlationId = extractCorrelationId(headers);

        LOG.infof("[%s] Received credit evaluation request for cedula: %s", correlationId, request.cedula);

        Span span = tracer.spanBuilder("rest.creditEvaluation")
            .setSpanKind(SpanKind.SERVER)
            .setAttribute("correlation.id", correlationId)
            .setAttribute("cedula", request.cedula)
            .setAttribute("amount", request.monto)
            .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return creditEvaluationService.evaluateCredit(
                    request.cedula,
                    request.monto,
                    request.salario,
                    correlationId
                )
                .map(evaluation -> {
                    CreditEvaluationResponse response = mapper.toResponse(evaluation);

                    LOG.infof("[%s] Credit evaluation completed - Status: %s",
                        correlationId, response.estado);

                    span.setAttribute("status", response.estado);
                    span.setAttribute("score", response.score);

                    return Response
                        .status(Response.Status.CREATED)
                        .entity(response)
                        .header(CORRELATION_ID_HEADER, correlationId)
                        .header("X-Response-Time", System.currentTimeMillis())
                        .build();
                })
                .onTermination().invoke(() -> span.end());
        }
    }

    private String extractCorrelationId(HttpHeaders headers) {
        String correlationId = headers.getHeaderString(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        return correlationId;
    }
}
