package com.fit.repository;

import com.fit.entity.Branch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchDAO extends JpaRepository<Branch, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Branch b WHERE b.id = :branchId")
    Optional<Branch> findByIdForUpdate(
        @Param("branchId") UUID branchId
    );

    List<Branch> findByRepository_IdOrderByCreatedAtAsc(UUID repositoryId);

    Optional<Branch> findByRepository_IdAndName(
        UUID repositoryId,
        String name
    );

    boolean existsByRepository_IdAndName(
        UUID repositoryId,
        String name
    );

    Optional<Branch> findByRepository_IdAndDefaultBranchTrue(
        UUID repositoryId
    );
}
