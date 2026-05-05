package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.repository.HibernateUtil;
import ru.culturalcenter.repository.UserRepository;

import java.util.List;
import java.util.Optional;

public final class JpaUserRepository extends JpaGenericRepository<User, Long> implements UserRepository {
    public JpaUserRepository(HibernateUtil hibernate) {
        super(hibernate, User.class);
    }

    @Override
    public Optional<User> findByLogin(String login) {
        return tx(em -> em.createQuery(
                        "select u from User u join fetch u.role where u.login = :login",
                        User.class)
                .setParameter("login", login)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst());
    }

    @Override
    public Optional<User> findById(Long id) {
        return tx(em -> em.createQuery(
                        "select u from User u join fetch u.role where u.userId = :id",
                        User.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst());
    }

    @Override
    public List<User> findAll() {
        return tx(em -> em.createQuery(
                        "select u from User u join fetch u.role",
                        User.class)
                .getResultList());
    }
}

