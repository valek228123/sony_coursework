package ru.culturalcenter.repository;

import ru.culturalcenter.model.entities.Role;
import ru.culturalcenter.model.entities.RoleName;

import java.util.Optional;

public interface RoleRepository extends GenericRepository<Role, Long> {
    Optional<Role> findByRoleName(RoleName roleName);
}

