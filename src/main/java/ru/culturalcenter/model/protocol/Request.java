package ru.culturalcenter.model.protocol;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Универсальная модель запроса.
 * Пример:
 * { "requestId":"123", "action":"event.list", "payload":{...} }
 */
public final class Request {
    private final String requestId;
    private final Long userId;
    private final String action;
    private final Map<String, Object> payload;

    @JsonCreator
    public Request(@JsonProperty("requestId") String requestId,
                   @JsonProperty("userId") Long userId,
                   @JsonProperty(value = "action", required = true) String action,
                   @JsonProperty("payload") Map<String, Object> payload,
                   @JsonProperty("data") Map<String, Object> data) {
        this.requestId = requestId;
        this.userId = userId;
        this.action = action;
        this.payload = payload != null ? payload : data;
    }

    public String getRequestId() {
        return requestId;
    }

    /**
     * Current authenticated user id for authorization checks.
     */
    public Long getUserId() {
        return userId;
    }

    public String getAction() {
        return action;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    /**
     * Alias for "payload" to support client format: { "action":"...", "data":{...} }.
     */
    public Map<String, Object> getData() {
        return payload;
    }
}

