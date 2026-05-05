package ru.culturalcenter.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Singleton-утилита для получения EntityManagerFactory/EntityManager.
 * RESOURCE_LOCAL: транзакции управляете вручную через EntityManager.getTransaction().
 */
public final class HibernateUtil {
    private static final String PU_NAME = "culturalCenterPU";
    private static volatile HibernateUtil instance;

    private final EntityManagerFactory emf;

    private HibernateUtil() {
        this.emf = Persistence.createEntityManagerFactory(PU_NAME);
    }

    public static HibernateUtil getInstance() {
        HibernateUtil local = instance;
        if (local == null) {
            synchronized (HibernateUtil.class) {
                local = instance;
                if (local == null) {
                    local = new HibernateUtil();
                    instance = local;
                }
            }
        }
        return local;
    }

    public EntityManagerFactory getEntityManagerFactory() {
        return emf;
    }

    public EntityManager createEntityManager() {
        return emf.createEntityManager();
    }

    public void shutdown() {
        if (emf.isOpen()) {
            emf.close();
        }
    }
}

