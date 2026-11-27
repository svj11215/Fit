package com.fit.service;

import com.fit.dto.FileUploadResponse;
import com.fit.engine.object.ObjectStorageService;
import com.fit.entity.RepositoryEntity;
import com.fit.entity.RepositoryFile;
import com.fit.repository.RepositoryDAO;
import com.fit.repository.RepositoryFileDAO;
import com.fit.repository.RepositoryWorkspaceDAO;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class RepositoryFileService {

    private final RepositoryDAO repositoryDAO;
    private final RepositoryFileDAO fileDAO;
    private final ObjectStorageService objectStorage;
    private final RepositoryWorkspaceDAO workspaceDAO;

    public RepositoryFileService(
            RepositoryDAO repositoryDAO,
            RepositoryFileDAO fileDAO,
            ObjectStorageService objectStorage,
            RepositoryWorkspaceDAO workspaceDAO
    ) {
        this.repositoryDAO = repositoryDAO;
        this.fileDAO = fileDAO;
        this.objectStorage = objectStorage;
        this.workspaceDAO = workspaceDAO;
    }

    @Transactional(rollbackFor = Exception.class)
    public FileUploadResponse upload(
            UUID repositoryId,
            String filePath,
            MultipartFile file
    ) throws IOException {

        // 1. Lock the workspace before changing repository state.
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

        // 3. Validate uploaded file.
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uploaded file cannot be empty"
            );
        }

        validateFilePath(filePath);

        // 4. Store content in the immutable shared object store.
        String hash = objectStorage.store(file.getBytes());

        // 5. Create or update repository file metadata.
        RepositoryFile repositoryFile = fileDAO
                .findByRepository_IdAndFilePath(
                        repositoryId,
                        filePath
                )
                .orElseGet(RepositoryFile::new);

        repositoryFile.setRepository(repository);
        repositoryFile.setFilePath(filePath);
        repositoryFile.setObjectHash(hash);
        repositoryFile.setFileSize(file.getSize());

        // Preserve committedObjectHash.
        // Uploading a new version must not silently change
        // the previously committed baseline.

        RepositoryFile saved = fileDAO.saveAndFlush(repositoryFile);

        return new FileUploadResponse(
                saved.getId(),
                repositoryId,
                saved.getFilePath(),
                saved.getObjectHash(),
                saved.getFileSize(),
                saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<RepositoryFile> getFiles(UUID repositoryId) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Repository not found"
            );
        }

        return fileDAO.findByRepository_Id(repositoryId);
    }

    private void validateFilePath(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File path cannot be empty"
            );
        }

        String normalized = filePath.replace('\\', '/');

        if (normalized.startsWith("/")
                || normalized.matches("^[a-zA-Z]:.*")
                || normalized.contains("//")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid repository file path"
            );
        }

        for (String part : normalized.split("/")) {
            if (part.equals(".") || part.equals("..")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Path traversal is not allowed"
                );
            }
        }
    }
}
