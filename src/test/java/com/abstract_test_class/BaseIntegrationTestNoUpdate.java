package com.abstract_test_class;

import org.springframework.data.jpa.repository.JpaRepository;

public abstract class BaseIntegrationTestNoUpdate<
        Repository extends JpaRepository<Entity, Long>,
        CreationDTO,
        InfoDTO,
        Service,
        Entity
        > extends BaseIntegrationTest<Repository, CreationDTO, Void, InfoDTO, Service, Entity> {

    @Override
    protected void updateEntity(Long id, Void dto) {
        throw new UnsupportedOperationException(
                "La actualización de esta entidad no está permitida. " +
                        "Las reglas de negocio no soportan modificaciones después de la creación."
        );
    }
}
