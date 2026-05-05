package ru.culturalcenter.service;

import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.impl.CulturalCenterServiceImpl;

/**
 * Фабрика для сборки service-слоя (удобно для подмены в тестах).
 */
public final class StubServiceFactory {
    private final RepositoryFactory repositories;

    public StubServiceFactory(RepositoryFactory repositories) {
        this.repositories = repositories;
    }

    public CulturalCenterService create() {
        return new CulturalCenterServiceImpl(repositories);
    }
}

