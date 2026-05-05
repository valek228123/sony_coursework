package ru.culturalcenter.client.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class Response {
    private String requestId;
    private String status; // OK / ERROR
    private Map<String, Object> data;
    private String error;

    public String getRequestId() {
        return requestId;
    }

    public String getStatus() {
        return status;
    }

    public Map<String, Object> getData() {
        return data;
    }

    public String getError() {
        return error;
    }

    public boolean isOk() {
        return "OK".equalsIgnoreCase(status);
    }
}

