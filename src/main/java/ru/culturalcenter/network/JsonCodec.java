package ru.culturalcenter.network;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.culturalcenter.model.protocol.Request;
import ru.culturalcenter.model.protocol.Response;

public final class JsonCodec {
    private final ObjectMapper mapper;

    private JsonCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public static JsonCodec defaultCodec() {
        ObjectMapper mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new JsonCodec(mapper);
    }

    public Request readRequest(String jsonLine) throws JsonProcessingException {
        return mapper.readValue(jsonLine, Request.class);
    }

    public String writeResponse(Response response) throws JsonProcessingException {
        return mapper.writeValueAsString(response);
    }
}