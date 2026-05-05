package ru.culturalcenter.client.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class Request {
    private final String requestId;
    private final Long userId;
    private final String action;
    private final Map<String, Object> data;

    public Request(String requestId, Long userId, String action, Map<String, Object> data) {
        this.requestId = requestId;
        this.userId = userId;
        this.action = action;
        this.data = data;
    }

    public static Request of(String action, Map<String, Object> data) {
        return new Request(UUID.randomUUID().toString(), null, action, data);
    }

    public static Request of(Long userId, String action, Map<String, Object> data) {
        return new Request(UUID.randomUUID().toString(), userId, action, data);
    }

    public String getRequestId() {
        return requestId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getAction() {
        return action;
    }

    public Map<String, Object> getData() {
        return data;
    }
}

