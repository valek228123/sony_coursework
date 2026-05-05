package ru.culturalcenter.client.network;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import ru.culturalcenter.client.model.Request;
import ru.culturalcenter.client.model.Response;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Simple NDJSON client: one request per line, one response per line.
 * Thread-safety: synchronize sendRequest so responses don't interleave.
 */
public final class NetworkClient implements AutoCloseable {
    private final ObjectMapper mapper;
    private final Socket socket;
    private final BufferedReader in;
    private final BufferedWriter out;

    public NetworkClient(String host, int port) throws IOException {
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.socket = new Socket(host, port);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    public synchronized Response sendRequest(Request request) throws IOException {
        Objects.requireNonNull(request, "request");

        String json;
        try {
            json = mapper.writeValueAsString(request);
        } catch (JsonProcessingException e) {
            throw new IOException("Failed to serialize request", e);
        }

        out.write(json);
        out.write("\n");
        out.flush();

        String line = in.readLine();
        if (line == null) {
            throw new IOException("Server disconnected");
        }

        try {
            return mapper.readValue(line, Response.class);
        } catch (JsonProcessingException e) {
            throw new IOException("Invalid response JSON", e);
        }
    }

    @Override
    public void close() throws IOException {
        try {
            out.close();
        } finally {
            try {
                in.close();
            } finally {
                socket.close();
            }
        }
    }
}

