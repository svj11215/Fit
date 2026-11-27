package com.fit.engine.file;

import com.fit.dto.FileStatusResponse;
import com.fit.engine.model.FileStatus;
import com.fit.entity.RepositoryFile;
import com.fit.repository.RepositoryFileDAO;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class FileStatusService {

    private final RepositoryFileDAO fileDAO;

    public FileStatusService(RepositoryFileDAO fileDAO) {
        this.fileDAO = fileDAO;
    }

    public List<FileStatusResponse> getFileStatuses(
            UUID repositoryId) {

        List<RepositoryFile> files =
                fileDAO.findByRepository_Id(repositoryId);

        return files.stream()
                .map(this::mapStatus)
                .toList();
    }

    private FileStatusResponse mapStatus(
            RepositoryFile file) {

        String currentHash = file.getObjectHash();
        String committedHash = file.getCommittedObjectHash();

        FileStatus status;

        if (committedHash == null) {
            status = FileStatus.ADDED;
        } else if (currentHash.equals(committedHash)) {
            status = FileStatus.UNCHANGED;
        } else {
            status = FileStatus.MODIFIED;
        }

        return new FileStatusResponse(
                file.getId(),
                file.getFilePath(),
                currentHash,
                committedHash,
                status
        );
    }
}
