package ru.culturalcenter.network;

import ru.culturalcenter.controller.RequestController;
import ru.culturalcenter.repository.HibernateRepositoryFactory;
import ru.culturalcenter.service.StubServiceFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Базовый многопоточный TCP-сервер на ServerSocket.
 * Принимает клиентов и передаёт обработку в пул потоков.
 */
public class Server {
    private final int port;
    private final ExecutorService clientPool;

    private volatile boolean running;
    private ServerSocket serverSocket;

    private final RequestController controller;

    public Server(int port, int poolSize) {
        this.port = port;
        this.clientPool = Executors.newFixedThreadPool(poolSize);
        var repositories = HibernateRepositoryFactory.getInstance();
        this.controller = new RequestController(
                new ru.culturalcenter.service.impl.CulturalCenterServiceImpl(repositories),
                new ru.culturalcenter.controller.AuthGuard(repositories.users())
        );
    }

    public void start() {
        running = true;
        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            while (running) {
                Socket client = ss.accept();
                clientPool.submit(new ClientHandler(client, controller));
            }
        } catch (SocketException e) {
            // accept() может упасть при stop() -> close()
            if (running) {
                throw new RuntimeException("Server socket error", e);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to start server on port " + port, e);
        } finally {
            stop();
        }
    }

    public void stop() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // ignore
            }
        }

        clientPool.shutdown();
        try {
            if (!clientPool.awaitTermination(3, TimeUnit.SECONDS)) {
                clientPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            clientPool.shutdownNow();
        }
    }
}

