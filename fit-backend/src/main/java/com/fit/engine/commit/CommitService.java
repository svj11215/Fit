package com.fit.engine.commit;

import com.fit.dto.CommitDetailResponse;
import com.fit.dto.CommitFileResponse;
import com.fit.dto.CommitResponse;
import com.fit.dto.CreateCommitRequest;
import com.fit.entity.Branch;
import com.fit.entity.Commit;
import com.fit.entity.CommitFile;
import com.fit.entity.CommitParent;
import com.fit.entity.RepositoryEntity;
import com.fit.entity.RepositoryFile;
import com.fit.entity.RepositoryWorkspace;
import com.fit.entity.StagingEntry;

import com.fit.repository.BranchDAO;
import com.fit.repository.CommitDAO;
import com.fit.repository.CommitFileDAO;
import com.fit.repository.CommitParentDAO;
import com.fit.repository.RepositoryDAO;
import com.fit.repository.RepositoryFileDAO;
import com.fit.repository.RepositoryWorkspaceDAO;
import com.fit.repository.StagingEntryDAO;

import com.fit.engine.object.ObjectStorageService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class CommitService {

    private final RepositoryDAO repositoryDAO;
    private final RepositoryFileDAO fileDAO;
    private final StagingEntryDAO stagingDAO;
    private final CommitDAO commitDAO;
    private final CommitFileDAO commitFileDAO;
    private final ObjectStorageService objectStorageService;
    private final BranchDAO branchDAO;
    private final CommitParentDAO commitParentDAO;
    private final RepositoryWorkspaceDAO workspaceDAO;

    public CommitService(
            RepositoryDAO repositoryDAO,
            RepositoryFileDAO fileDAO,
            StagingEntryDAO stagingDAO,
            CommitDAO commitDAO,
            CommitFileDAO commitFileDAO,
            ObjectStorageService objectStorageService,
            BranchDAO branchDAO,
            CommitParentDAO commitParentDAO,
            RepositoryWorkspaceDAO workspaceDAO) {

        this.repositoryDAO = repositoryDAO;
        this.fileDAO = fileDAO;
        this.stagingDAO = stagingDAO;
        this.commitDAO = commitDAO;
        this.commitFileDAO = commitFileDAO;
        this.objectStorageService = objectStorageService;
        this.branchDAO = branchDAO;
        this.commitParentDAO = commitParentDAO;
        this.workspaceDAO = workspaceDAO;
    }

    @Transactional(rollbackFor = Exception.class)
    public CommitResponse createCommit(
            UUID repositoryId,
            CreateCommitRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Commit request is required"
            );
        }

        if (request.branchId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Branch ID is required"
            );
        }

        String message = request.message();

        // 1. Validate commit message.
        if (message == null || message.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Commit message is required"
            );
        }

        String cleanMessage = message.trim();

        if (cleanMessage.length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Commit message cannot exceed 1000 characters"
            );
        }

        // 2. Verify that the repository exists.
        RepositoryEntity repository = repositoryDAO.findById(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repository not found"
                ));

        // 3. Lock and retrieve the repository workspace.
        RepositoryWorkspace workspace = workspaceDAO
                .findByRepositoryIdForUpdate(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Repository workspace has not been initialized"
                ));

        // Only the currently checked-out branch can receive commits.
        if (!workspace.getActiveBranch().getId().equals(request.branchId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot commit to an inactive branch. "
                            + "Checkout the branch first."
            );
        }

        // Lock and validate the selected branch.
        Branch branch = branchDAO.findByIdForUpdate(request.branchId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found"
                ));

        if (!branch.getRepository().getId().equals(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Branch does not belong to this repository"
            );
        }

        Commit parentCommit = branch.getHeadCommit();

        if (parentCommit != null &&
                !parentCommit.getRepository().getId().equals(repositoryId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Branch HEAD references a commit from another repository"
            );
        }

        // 3. Retrieve the staged entries.
        List<StagingEntry> stagedEntries = stagingDAO
                .findByRepository_IdOrderByStagedAtAsc(repositoryId);

        if (stagedEntries.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot create a commit because no files are staged"
            );
        }

        // 4. Sort snapshot entries by file path for deterministic results.
        stagedEntries.sort(
                Comparator.comparing(StagingEntry::getFilePath)
        );

        // 5. Validate every staged entry before creating the commit.
        List<RepositoryFile> workingFiles = new java.util.ArrayList<>();

        for (StagingEntry stagedEntry : stagedEntries) {

            RepositoryFile workingFile = fileDAO
                    .findByRepository_IdAndFilePath(
                            repositoryId,
                            stagedEntry.getFilePath()
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Staged file no longer exists: "
                                    + stagedEntry.getFilePath()
                    ));

            if (!objectStorageService.exists(
                    stagedEntry.getObjectHash())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Stored object is missing for file: "
                                + stagedEntry.getFilePath()
                );
            }

            workingFiles.add(workingFile);
        }

        // 6. Create the commit metadata record.
        Commit commit = new Commit();
        commit.setRepository(repository);
        commit.setMessage(cleanMessage);

        Commit savedCommit = commitDAO.save(commit);

        // 7. Preserve the exact staged versions in the commit snapshot.
        List<CommitFile> snapshotFiles = new java.util.ArrayList<>();

        for (StagingEntry stagedEntry : stagedEntries) {

            CommitFile commitFile = new CommitFile();

            commitFile.setCommit(savedCommit);
            commitFile.setFilePath(stagedEntry.getFilePath());

            // IMPORTANT: Use the staged hash, not the current file hash.
            commitFile.setObjectHash(stagedEntry.getObjectHash());

            snapshotFiles.add(commitFile);
        }

        commitFileDAO.saveAll(snapshotFiles);

        if (parentCommit != null) {
            CommitParent parent = new CommitParent();
            parent.setCommit(savedCommit);
            parent.setParentCommit(parentCommit);

            commitParentDAO.save(parent);
        }

        branch.setHeadCommit(savedCommit);
        branchDAO.save(branch);

        // 8. Update the committed baseline using staged hashes.
        for (int i = 0; i < stagedEntries.size(); i++) {

            StagingEntry stagedEntry = stagedEntries.get(i);
            RepositoryFile workingFile = workingFiles.get(i);

            workingFile.setCommittedObjectHash(
                    stagedEntry.getObjectHash()
            );
        }

        fileDAO.saveAll(workingFiles);

        // 9. Remove only the staging entries included in this commit.
        stagingDAO.deleteAll(stagedEntries);

        // 10. Return the created commit details.
        return new CommitResponse(
                savedCommit.getId(),
                repository.getId(),
                savedCommit.getMessage(),
                savedCommit.getCreatedAt(),
                snapshotFiles.size()
        );
    }

    @Transactional(readOnly = true)
    public List<CommitResponse> getCommitHistory(UUID repositoryId) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Repository not found"
            );
        }

        return commitDAO
                .findByRepository_IdOrderByCreatedAtDesc(repositoryId)
                .stream()
                .map(commit -> new CommitResponse(
                        commit.getId(),
                        commit.getRepository().getId(),
                        commit.getMessage(),
                        commit.getCreatedAt(),
                        commitFileDAO
                                .findByCommit_IdOrderByFilePathAsc(
                                        commit.getId()
                                )
                                .size()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public CommitDetailResponse getCommitDetails(
            UUID repositoryId,
            UUID commitId) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Repository not found"
            );
        }

        Commit commit = commitDAO.findById(commitId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Commit not found"
                ));

        // A commit must belong to the requested repository.
        if (!commit.getRepository().getId().equals(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Commit not found"
            );
        }

        List<CommitFileResponse> files = commitFileDAO
            .findByCommit_IdOrderByFilePathAsc(commitId)
            .stream()
            .map(file -> new CommitFileResponse(
                    file.getId(),
                    file.getFilePath(),
                    file.getObjectHash()
            ))
            .toList();

        return new CommitDetailResponse(
                commit.getId(),
                commit.getRepository().getId(),
                commit.getMessage(),
                commit.getCreatedAt(),
                files.size(),
                files
        );
    }

    @Transactional(readOnly = true)
    public List<CommitFileResponse> getCommitFiles(
            UUID repositoryId,
            UUID commitId) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Repository not found"
            );
        }

        Commit commit = commitDAO.findById(commitId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Commit not found"
                ));

        if (!commit.getRepository().getId().equals(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Commit not found"
            );
        }

        return commitFileDAO
                .findByCommit_IdOrderByFilePathAsc(commitId)
                .stream()
                .map(file -> new CommitFileResponse(
                        file.getId(),
                        file.getFilePath(),
                        file.getObjectHash()
                ))
                .toList();
    }
}
