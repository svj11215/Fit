package com.fit.repository;

import com.fit.entity.RepositoryFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositoryFileDAO
        extends JpaRepository<RepositoryFile, UUID> {

    List<RepositoryFile> findByRepository_Id(UUID repositoryId);

    List<RepositoryFile> findByRepository_IdOrderByFilePathAsc(
            UUID repositoryId
    );

    Optional<RepositoryFile> findByRepository_IdAndFilePath(
            UUID repositoryId,
            String filePath
    );

    void deleteByRepository_Id(UUID repositoryId);
}
