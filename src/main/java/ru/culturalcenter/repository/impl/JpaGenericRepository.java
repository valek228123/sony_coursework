package ru.culturalcenter.repository.impl;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import ru.culturalcenter.repository.GenericRepository;
import ru.culturalcenter.repository.HibernateUtil;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public abstract class JpaGenericRepository<T, ID> implements GenericRepository<T, ID> {
    private final HibernateUtil hibernate;
    private final Class<T> entityClass;

    protected JpaGenericRepository(HibernateUtil hibernate, Class<T> entityClass) {
        this.hibernate = hibernate;
        this.entityClass = entityClass;
    }

    protected HibernateUtil hibernate() {
        return hibernate;
    }

    protected <R> R tx(Function<EntityManager, R> work) {
        try (EntityManager em = hibernate.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                R result = work.apply(em);
                tx.commit();
                return result;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    try {
                        tx.rollback();
                    } catch (RuntimeException ignored) {
                        // ignore rollback failure, keep original exception
                    }
                }
                throw e;
            }
        }
    }

    protected void txVoid(Function<EntityManager, Void> work) {
        tx(work);
    }

    @Override
    public T save(T entity) {
        return tx(em -> em.merge(entity));
    }

    @Override
    public Optional<T> findById(ID id) {
        return tx(em -> Optional.ofNullable(em.find(entityClass, id)));
    }

    @Override
    public List<T> findAll() {
        String ql = "select e from " + entityClass.getSimpleName() + " e";
        return tx(em -> em.createQuery(ql, entityClass).getResultList());
    }

    @Override
    public void delete(T entity) {
        txVoid(em -> {
            T managed = em.contains(entity) ? entity : em.merge(entity);
            em.remove(managed);
            return null;
        });
    }
}

