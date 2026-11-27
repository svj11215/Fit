package com.fit.engine.staging;

import com.fit.dto.StagingEntryResponse;
import com.fit.entity.RepositoryEntity;
import com.fit.entity.RepositoryFile;
import com.fit.entity.StagingEntry;
import com.fit.repository.RepositoryDAO;
import com.fit.repository.RepositoryFileDAO;
import com.fit.repository.RepositoryWorkspaceDAO;
import com.fit.repository.StagingEntryDAO;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class StagingService {

    private final RepositoryDAO repositoryDAO;
    private final RepositoryFileDAO fileDAO;
    private final StagingEntryDAO stagingDAO;
    private final RepositoryWorkspaceDAO workspaceDAO;

    public StagingService(
            RepositoryDAO repositoryDAO,
            RepositoryFileDAO fileDAO,
            StagingEntryDAO stagingDAO,
            RepositoryWorkspaceDAO workspaceDAO
    ) {
        this.repositoryDAO = repositoryDAO;
        this.fileDAO = fileDAO;
        this.stagingDAO = stagingDAO;
        this.workspaceDAO = workspaceDAO;
    }

    @Transactional
    public StagingEntryResponse stageFile(
            UUID repositoryId,
            String filePath
    ) {

        if (filePath == null || filePath.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File path is required"
            );
        }

        // 1. Lock the workspace before changing staging state.
        workspaceDAO.findByRepositoryIdForUpdate(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Repository workspace has not been initialized"
                ));

        // 2. Verify repository existence.
        RepositoryEntity repository = repositoryDAO
                .findById(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repository not found"
                ));

        // 3. Find the requested repository file.
        RepositoryFile file = fileDAO
                .findByRepository_IdAndFilePath(repositoryId, filePath)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "File not found in this repository"
                ));

        // 4. Create or update the staging entry.
        StagingEntry entry = stagingDAO
                .findByRepository_IdAndFilePath(repositoryId, filePath)
                .orElseGet(StagingEntry::new);

        entry.setRepository(repository);
        entry.setFilePath(file.getFilePath());

        // Capture the current object version at staging time.
        entry.setObjectHash(file.getObjectHash());

        // Refresh timestamp when staged again.
        entry.setStagedAt(LocalDateTime.now());

        StagingEntry savedEntry = stagingDAO.saveAndFlush(entry);

        return mapToResponse(savedEntry);
    }

    @Transactional
    public void unstageFile(
            UUID repositoryId,
            String filePath
    ) {

        if (filePath == null || filePath.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File path is required"
            );
        }

        // Lock the workspace before modifying staging state.
        workspaceDAO.findByRepositoryIdForUpdate(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Repository workspace has not been initialized"
                ));

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Repository not found"
            );
        }

        // Removing a nonexistent staging entry is harmless.
        stagingDAO.deleteByRepository_IdAndFilePath(
                repositoryId,
                filePath
        );
    }

    @Transactional(readOnly = true)
    public List<StagingEntryResponse> getStagedFiles(
            UUID repositoryId
    ) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Repository not found"
            );
        }

        return stagingDAO
                .findByRepository_IdOrderByStagedAtAsc(repositoryId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private StagingEntryResponse mapToResponse(
            StagingEntry entry
    ) {

        return new StagingEntryResponse(
                entry.getId(),
                entry.getRepository().getId(),
                entry.getFilePath(),
                entry.getObjectHash(),
                entry.getStagedAt()
        );
    }
}
