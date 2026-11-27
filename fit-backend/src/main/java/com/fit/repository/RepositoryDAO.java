package com.fit.repository;

import com.fit.entity.RepositoryEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RepositoryDAO
        extends JpaRepository<RepositoryEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RepositoryEntity r WHERE r.id = :repositoryId")
    Optional<RepositoryEntity> findByIdForUpdate(
        @Param("repositoryId") UUID repositoryId
    );
}

