package com.fit.repository;

import com.fit.entity.StagingEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StagingEntryDAO
        extends JpaRepository<StagingEntry, UUID> {

    List<StagingEntry> findByRepository_IdOrderByStagedAtAsc(
            UUID repositoryId
    );

    Optional<StagingEntry> findByRepository_IdAndFilePath(
            UUID repositoryId,
            String filePath
    );

    void deleteByRepository_IdAndFilePath(
            UUID repositoryId,
            String filePath
    );

    void deleteByRepository_Id(UUID repositoryId);
}
