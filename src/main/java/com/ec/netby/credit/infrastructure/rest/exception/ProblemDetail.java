package com.ec.netby.credit.infrastructure.rest.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * RFC 7807 Problem Details for HTTP APIs
 * https://datatracker.ietf.org/doc/html/rfc7807
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProblemDetail {

    @JsonProperty("type")
    private String type;

    @JsonProperty("title")
    private String title;

    @JsonProperty("status")
    private int status;

    @JsonProperty("detail")
    private String detail;

    @JsonProperty("instance")
    private String instance;

    @JsonProperty("timestamp")
    private Instant timestamp;

    @JsonProperty("correlation_id")
    private String correlationId;

    @JsonProperty("errors")
    private Map<String, Object> errors;

    public ProblemDetail() {
        this.timestamp = Instant.now();
    }

    public static Builder builder() {
        return new Builder();
    }

    // Getters and Setters
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getInstance() { return instance; }
    public void setInstance(String instance) { this.instance = instance; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public Map<String, Object> getErrors() { return errors; }
    public void setErrors(Map<String, Object> errors) { this.errors = errors; }

    public static class Builder {
        private final ProblemDetail problem = new ProblemDetail();

        public Builder type(String type) {
            problem.type = type;
            return this;
        }

        public Builder title(String title) {
            problem.title = title;
            return this;
        }

        public Builder status(int status) {
            problem.status = status;
            return this;
        }

        public Builder detail(String detail) {
            problem.detail = detail;
            return this;
        }

        public Builder instance(String instance) {
            problem.instance = instance;
            return this;
        }

        public Builder correlationId(String correlationId) {
            problem.correlationId = correlationId;
            return this;
        }

        public Builder errors(Map<String, Object> errors) {
            problem.errors = errors;
            return this;
        }

        public Builder addError(String key, Object value) {
            if (problem.errors == null) {
                problem.errors = new HashMap<>();
            }
            problem.errors.put(key, value);
            return this;
        }

        public ProblemDetail build() {
            return problem;
        }
    }
}
