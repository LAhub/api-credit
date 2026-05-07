package com.ec.netby.credit.infrastructure.grpc;

import com.ec.netby.credit.domain.exception.RiskServiceException;
import com.ec.netby.credit.domain.model.Debt;
import com.ec.netby.credit.domain.model.RiskData;
import com.ec.netby.credit.domain.port.RiskServicePort;
import com.ec.netby.risk.grpc.DebtListResponse;
import com.ec.netby.risk.grpc.RiskRequest;
import com.ec.netby.risk.grpc.RiskService;
import com.ec.netby.risk.grpc.ScoreResponse;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.quarkus.grpc.GrpcClient;
import io.smallrye.faulttolerance.api.CircuitBreakerName;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.jboss.logging.Logger;

import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * gRPC Client Adapter with Resilience and Observability
 * Implements domain port using Mutiny reactive programming
 */
@ApplicationScoped
public class RiskServiceGrpcAdapter implements RiskServicePort {

    private static final Logger LOG = Logger.getLogger(RiskServiceGrpcAdapter.class);

    @Inject
    @GrpcClient("risk-service")
    RiskService riskServiceClient;

    @Inject
    Tracer tracer;

    @Override
    @Retry(
        maxRetries = 3,
        delay = 500,
        delayUnit = ChronoUnit.MILLIS,
        jitter = 200,
        retryOn = {StatusRuntimeException.class, RiskServiceException.class}
    )
    @Timeout(value = 5, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(
        requestVolumeThreshold = 10,
        failureRatio = 0.5,
        delay = 10,
        delayUnit = ChronoUnit.SECONDS,
        successThreshold = 3
    )
    @CircuitBreakerName("risk-service-circuit-breaker")
    @Fallback(fallbackMethod = "fallbackRiskData")
    public Uni<RiskData> evaluateRisk(String cedula, String correlationId) {
        LOG.infof("[%s] Calling Risk Service for cedula: %s", correlationId, cedula);

        Span span = tracer.spanBuilder("grpc.client.risk.evaluate")
            .setSpanKind(SpanKind.CLIENT)
            .setAttribute("correlation.id", correlationId)
            .setAttribute("cedula", cedula)
            .startSpan();

        try (Scope scope = span.makeCurrent()) {
            RiskRequest request = RiskRequest.newBuilder()
                .setCedula(cedula)
                .setCorrelationId(correlationId)
                .build();

            // Parallel reactive calls using Mutiny
            Uni<ScoreResponse> scoreUni = riskServiceClient.getScore(request)
                .onFailure().transform(this::mapGrpcException);

            Uni<DebtListResponse> debtsUni = riskServiceClient.getDebts(request)
                .onFailure().transform(this::mapGrpcException);

            // Combine both responses in parallel
            return Uni.combine().all()
                .unis(scoreUni, debtsUni)
                .asTuple()
                .map(tuple -> {
                    ScoreResponse scoreResponse = tuple.getItem1();
                    DebtListResponse debtResponse = tuple.getItem2();

                    LOG.infof("[%s] Risk data received - Score: %d, Debts: %d",
                        correlationId, scoreResponse.getScore(), debtResponse.getDebtsCount());

                    span.setAttribute("score", scoreResponse.getScore());
                    span.setAttribute("debts.count", debtResponse.getDebtsCount());

                    return mapToRiskData(scoreResponse, debtResponse);
                })
                .onTermination().invoke(() -> span.end());
        }
    }

    /**
     * Fallback method for circuit breaker
     */
    private Uni<RiskData> fallbackRiskData(String cedula, String correlationId) {
        LOG.warnf("[%s] Circuit breaker activated - Using fallback for cedula: %s", correlationId, cedula);

        // Conservative fallback: low score to reject by default
        RiskData fallbackData = new RiskData(50, Collections.emptyList(), correlationId);
        return Uni.createFrom().item(fallbackData);
    }

    /**
     * Map gRPC exceptions to domain exceptions
     */
    private Throwable mapGrpcException(Throwable throwable) {
        if (throwable instanceof StatusRuntimeException) {
            StatusRuntimeException statusEx = (StatusRuntimeException) throwable;
            Status status = statusEx.getStatus();
            String message = String.format("Risk service error: %s - %s",
                status.getCode(), status.getDescription());

            LOG.error(message, throwable);
            return new RiskServiceException(message, throwable);
        }

        LOG.error("Unexpected error calling risk service", throwable);
        return new RiskServiceException("Unexpected error calling risk service", throwable);
    }

    /**
     * Map gRPC responses to domain model
     * Prevents gRPC types from leaking into domain
     */
    private RiskData mapToRiskData(ScoreResponse scoreResponse, DebtListResponse debtResponse) {
        List<Debt> debts = debtResponse.getDebtsList().stream()
            .map(grpcDebt -> new Debt(
                grpcDebt.getAmount(),
                grpcDebt.getMonthlyPayment(),
                grpcDebt.getCreditor()
            ))
            .collect(Collectors.toList());

        return new RiskData(
            scoreResponse.getScore(),
            debts,
            scoreResponse.getCorrelationId()
        );
    }
}
