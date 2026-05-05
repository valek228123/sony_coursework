package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Role;
import ru.culturalcenter.model.entities.RoleName;
import ru.culturalcenter.repository.HibernateUtil;
import ru.culturalcenter.repository.RoleRepository;

import java.util.Optional;

public final class JpaRoleRepository extends JpaGenericRepository<Role, Long> implements RoleRepository {
    public JpaRoleRepository(HibernateUtil hibernate) {
        super(hibernate, Role.class);
    }

    @Override
    public Optional<Role> findByRoleName(RoleName roleName) {
        return tx(em -> em.createQuery(
                        "select r from Role r where r.roleName = :roleName",
                        Role.class)
                .setParameter("roleName", roleName)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst());
    }
}

