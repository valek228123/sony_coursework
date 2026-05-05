package ru.culturalcenter.network;

import ru.culturalcenter.controller.RequestController;
import ru.culturalcenter.model.protocol.Request;
import ru.culturalcenter.model.protocol.Response;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Обработчик одного клиента. Экземпляр выполняется в пуле потоков.
 * Протокол: одна JSON-команда в строке (NDJSON), одна JSON-ответ-строка в ответ.
 */
public final class ClientHandler implements Runnable {
    private final Socket socket;
    private final RequestController controller;
    private final JsonCodec codec;
    private final SessionRegistry sessions = SessionRegistry.getInstance();

    public ClientHandler(Socket socket, RequestController controller) {
        this.socket = socket;
        this.controller = controller;
        this.codec = JsonCodec.defaultCodec();
    }

    @Override
    public void run() {
        Long sessionUserId = null;
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8))) {

            String line;
            while ((line = in.readLine()) != null) {
                Request req;
                try {
                    req = codec.readRequest(line);
                } catch (Exception e) {
                    Response bad = Response.error(null, "BAD_REQUEST", "Invalid JSON request");
                    out.write(codec.writeResponse(bad));
                    out.write("\n");
                    out.flush();
                    continue;
                }

                Response resp = controller.handle(req);

                // track session: on successful login register userId; on logout unregister
                if ("OK".equals(resp.getStatus())) {
                    if ("auth.login".equals(req.getAction()) || "auth.register".equals(req.getAction())) {
                        Object user = resp.getData() != null ? resp.getData().get("user") : null;
                        if (user instanceof java.util.Map<?,?> m) {
                            Object uid = m.get("userId");
                            if (uid instanceof Number n) {
                                sessionUserId = n.longValue();
                                sessions.login(sessionUserId);
                            }
                        }
                    } else if ("auth.logout".equals(req.getAction())) {
                        sessions.logout(sessionUserId);
                        sessionUserId = null;
                    }
                }

                out.write(codec.writeResponse(resp));
                out.write("\n");
                out.flush();
            }
        } catch (Exception e) {
            // клиент отключился / сетевой сбой
        } finally {
            sessions.logout(sessionUserId);
        }
    }
}

