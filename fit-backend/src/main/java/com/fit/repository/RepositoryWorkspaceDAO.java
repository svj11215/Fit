package com.fit.repository;

import com.fit.entity.RepositoryWorkspace;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RepositoryWorkspaceDAO
        extends JpaRepository<RepositoryWorkspace, UUID> {

    Optional<RepositoryWorkspace> findByRepository_Id(
            UUID repositoryId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT w
        FROM RepositoryWorkspace w
        WHERE w.repository.id = :repositoryId
        """)
    Optional<RepositoryWorkspace> findByRepositoryIdForUpdate(
            @Param("repositoryId") UUID repositoryId
    );
}
