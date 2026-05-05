package ru.culturalcenter;

import ru.culturalcenter.bootstrap.DataInitializer;
import ru.culturalcenter.network.Server;
import ru.culturalcenter.repository.HibernateRepositoryFactory;

public final class App {
    private App() {}


    public static void main(String[] args) {
        int port = 5050;
        int poolSize = Runtime.getRuntime().availableProcessors();

        // Ensure reference data exists (roles etc.)
        new DataInitializer(HibernateRepositoryFactory.getInstance()).init();

        Server server = new Server(port, poolSize);
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "shutdown-hook"));

        server.start();
    }
}

