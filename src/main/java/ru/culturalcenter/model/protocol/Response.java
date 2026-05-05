package ru.culturalcenter.model.protocol;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Универсальная модель ответа.
 * Формат:
 * { "status":"OK" | "ERROR", "data":{...}, "error":"message" }
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class Response {
    private final String requestId; // optional
    private final String status;
    private final Map<String, Object> data;
    private final String error;

    @JsonCreator
    public Response(@JsonProperty("requestId") String requestId,
                    @JsonProperty("status") String status,
                    @JsonProperty("data") Map<String, Object> data,
                    @JsonProperty("error") String error) {
        this.requestId = requestId;
        this.status = status;
        this.data = data;
        this.error = error;
    }

    public static Response ok(String requestId, Map<String, Object> data) {
        return new Response(requestId, "OK", data, null);
    }

    public static Response error(String requestId, String code, String message) {
        // code is kept for backward compatibility with callers, but output format uses message only
        return new Response(requestId, "ERROR", null, message);
    }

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
}

