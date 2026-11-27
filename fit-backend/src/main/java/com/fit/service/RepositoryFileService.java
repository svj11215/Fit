package com.fit.service;

import com.fit.dto.FileUploadResponse;
import com.fit.engine.object.ObjectStorageService;
import com.fit.entity.RepositoryEntity;
import com.fit.entity.RepositoryFile;
import com.fit.repository.RepositoryDAO;
import com.fit.repository.RepositoryFileDAO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class RepositoryFileService {

    private final RepositoryDAO repositoryDAO;
    private final RepositoryFileDAO fileDAO;
    private final ObjectStorageService objectStorage;

    public RepositoryFileService(
            RepositoryDAO repositoryDAO,
            RepositoryFileDAO fileDAO,
            ObjectStorageService objectStorage) {

        this.repositoryDAO = repositoryDAO;
        this.fileDAO = fileDAO;
        this.objectStorage = objectStorage;
    }

    @Transactional
    public FileUploadResponse upload(
            UUID repositoryId,
            String filePath,
            MultipartFile file) throws IOException {

        RepositoryEntity repository = repositoryDAO
                .findById(repositoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Repository not found"));

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Uploaded file cannot be empty");
        }

        validateFilePath(filePath);

        String hash = objectStorage.store(file.getBytes());

        RepositoryFile repositoryFile = fileDAO
                .findByRepository_IdAndFilePath(
                        repositoryId, filePath)
                .orElseGet(RepositoryFile::new);

        repositoryFile.setRepository(repository);
        repositoryFile.setFilePath(filePath);
        repositoryFile.setObjectHash(hash);
        repositoryFile.setFileSize(file.getSize());

        RepositoryFile saved = fileDAO.save(repositoryFile);

        return new FileUploadResponse(
                saved.getId(),
                repositoryId,
                saved.getFilePath(),
                saved.getObjectHash(),
                saved.getFileSize(),
                saved.getCreatedAt()
        );
    }

    public List<RepositoryFile> getFiles(UUID repositoryId) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new IllegalArgumentException(
                    "Repository not found");
        }

        return fileDAO.findByRepository_Id(repositoryId);
    }

    private void validateFilePath(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException(
                    "File path cannot be empty");
        }

        String normalized = filePath.replace('\\', '/');

        if (normalized.startsWith("/")
                || normalized.matches("^[a-zA-Z]:.*")
                || normalized.contains("//")) {
            throw new IllegalArgumentException(
                    "Invalid repository file path");
        }

        for (String part : normalized.split("/")) {
            if (part.equals(".") || part.equals("..")) {
                throw new IllegalArgumentException(
                        "Path traversal is not allowed");
            }
        }
    }
}
