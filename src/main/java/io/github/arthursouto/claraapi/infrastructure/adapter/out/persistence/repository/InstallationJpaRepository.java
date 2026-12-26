package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence.entity.InstallationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InstallationJpaRepository extends JpaRepository<InstallationEntity, Long> {

    @Query("select i from InstallationEntity i join fetch i.customer where i.inviteCode = :code")
    Optional<InstallationEntity> findByInviteCode(@Param("code") String code);
}
