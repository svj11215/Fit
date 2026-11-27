package com.fit.engine.branch;

import com.fit.dto.CheckoutResponse;
import com.fit.dto.WorkspaceResponse;
import com.fit.engine.commit.CommitSnapshotService;
import com.fit.engine.hashing.HashingEngine;
import com.fit.engine.object.ObjectStorageService;
import com.fit.entity.Branch;
import com.fit.entity.RepositoryEntity;
import com.fit.entity.RepositoryFile;
import com.fit.entity.RepositoryWorkspace;
import com.fit.entity.StagingEntry;
import com.fit.repository.BranchDAO;
import com.fit.repository.RepositoryDAO;
import com.fit.repository.RepositoryFileDAO;
import com.fit.repository.RepositoryWorkspaceDAO;
import com.fit.repository.StagingEntryDAO;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class RepositoryWorkspaceService {

    private final RepositoryDAO repositoryDAO;
    private final BranchDAO branchDAO;
    private final RepositoryWorkspaceDAO workspaceDAO;
    private final RepositoryFileDAO repositoryFileDAO;
    private final StagingEntryDAO stagingEntryDAO;
    private final CommitSnapshotService snapshotService;
    private final ObjectStorageService objectStorageService;

    public RepositoryWorkspaceService(
            RepositoryDAO repositoryDAO,
            BranchDAO branchDAO,
            RepositoryWorkspaceDAO workspaceDAO,
            RepositoryFileDAO repositoryFileDAO,
            StagingEntryDAO stagingEntryDAO,
            CommitSnapshotService snapshotService,
            ObjectStorageService objectStorageService
    ) {
        this.repositoryDAO = repositoryDAO;
        this.branchDAO = branchDAO;
        this.workspaceDAO = workspaceDAO;
        this.repositoryFileDAO = repositoryFileDAO;
        this.stagingEntryDAO = stagingEntryDAO;
        this.snapshotService = snapshotService;
        this.objectStorageService = objectStorageService;
    }

    @Transactional
    public WorkspaceResponse initializeWorkspace(UUID repositoryId) {

        RepositoryEntity repository = repositoryDAO
                .findByIdForUpdate(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repository not found"
                ));

        var existingWorkspace =
                workspaceDAO.findByRepository_Id(repositoryId);

        if (existingWorkspace.isPresent()) {
            return toResponse(existingWorkspace.get());
        }

        Branch defaultBranch = branchDAO
                .findByRepository_IdAndDefaultBranchTrue(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Repository does not have a default branch"
                ));

        RepositoryWorkspace workspace = new RepositoryWorkspace();
        workspace.setRepository(repository);
        workspace.setActiveBranch(defaultBranch);

        RepositoryWorkspace savedWorkspace =
                workspaceDAO.saveAndFlush(workspace);

        return toResponse(savedWorkspace);
    }

    @Transactional(readOnly = true)
    public WorkspaceResponse getWorkspace(UUID repositoryId) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Repository not found"
            );
        }

        RepositoryWorkspace workspace = workspaceDAO
                .findByRepository_Id(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repository workspace has not been initialized"
                ));

        return toResponse(workspace);
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkspaceResponse switchBranchPreservingStagedChanges(
            UUID repositoryId,
            UUID targetBranchId) {

        if (repositoryId == null || targetBranchId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Repository ID and target branch ID are required"
            );
        }

        // Lock workspace first, matching the lock order used by upload,
        // staging, commit, and checkout operations.
        RepositoryWorkspace workspace = workspaceDAO
                .findByRepositoryIdForUpdate(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repository workspace has not been initialized"
                ));

        Branch currentBranch = workspace.getActiveBranch();

        Branch targetBranch = branchDAO
                .findByIdForUpdate(targetBranchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Target branch not found"
                ));

        if (!targetBranch.getRepository().getId().equals(repositoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Target branch does not belong to this repository"
            );
        }

        if (currentBranch.getId().equals(targetBranchId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Target branch is already active"
            );
        }

        // This operation is specifically for carrying staged changes.
        List<StagingEntry> stagedEntries =
                stagingEntryDAO.findByRepository_IdOrderByStagedAtAsc(
                        repositoryId
                );

        if (stagedEntries.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No staged changes to carry to the target branch"
            );
        }

        // Reconstruct the target branch's complete committed snapshot.
        Map<String, String> targetSnapshot =
                snapshotService.reconstructSnapshot(
                        repositoryId,
                        targetBranch.getHeadCommit() == null
                                ? null
                                : targetBranch.getHeadCommit().getId()
                );

        // Read the current working metadata.
        List<RepositoryFile> repositoryFiles =
                repositoryFileDAO.findByRepository_IdOrderByFilePathAsc(
                        repositoryId
                );

        Map<String, RepositoryFile> currentFiles = new HashMap<>();

        for (RepositoryFile file : repositoryFiles) {
            currentFiles.put(file.getFilePath(), file);
        }

        // Do not allow this operation to carry additions or deletions.
        if (!currentFiles.keySet().equals(targetSnapshot.keySet())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot carry changes: current and target branches "
                            + "have different file paths"
            );
        }

        Map<String, StagingEntry> stagedByPath = new HashMap<>();

        for (StagingEntry staged : stagedEntries) {
            stagedByPath.put(staged.getFilePath(), staged);
        }

        // Every difference from the target snapshot must be staged.
        // Staged hashes must match the current working file versions.
        for (Map.Entry<String, RepositoryFile> entry :
                currentFiles.entrySet()) {

            String filePath = entry.getKey();
            RepositoryFile currentFile = entry.getValue();

            StagingEntry staged = stagedByPath.get(filePath);
            String targetHash = targetSnapshot.get(filePath);

            if (staged == null) {
                if (!currentFile.getObjectHash().equals(targetHash)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Unstaged change detected: " + filePath
                    );
                }
            } else {
                if (!staged.getObjectHash().equals(
                        currentFile.getObjectHash())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Staged version does not match working file: "
                                    + filePath
                    );
                }

                if (!objectStorageService.exists(staged.getObjectHash())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Stored object is missing for: " + filePath
                    );
                }
            }
        }

        // Preserve all working files and staging entries.
        // Only change which branch is active.
        workspace.setActiveBranch(targetBranch);
        RepositoryWorkspace saved = workspaceDAO.saveAndFlush(workspace);

        return toResponse(saved);
    }

    @Transactional(rollbackFor = Exception.class)
    public CheckoutResponse checkout(
            UUID repositoryId,
            UUID targetBranchId
    ) {

        if (repositoryId == null || targetBranchId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Repository ID and target branch ID are required"
            );
        }

        // 1. Lock the workspace to serialize checkout operations.
        RepositoryWorkspace workspace = workspaceDAO
                .findByRepositoryIdForUpdate(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repository workspace has not been initialized"
                ));

        Branch currentBranch = workspace.getActiveBranch();

        // 2. Lock both branches in a deterministic order.
        Set<UUID> branchIds = new HashSet<>();
        branchIds.add(currentBranch.getId());
        branchIds.add(targetBranchId);

        List<UUID> orderedBranchIds = new ArrayList<>(branchIds);
        orderedBranchIds.sort(UUID::compareTo);

        Branch targetBranch = null;

        for (UUID branchId : orderedBranchIds) {

            Branch lockedBranch = branchDAO
                    .findByIdForUpdate(branchId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Branch not found"
                    ));

            if (branchId.equals(targetBranchId)) {
                targetBranch = lockedBranch;
            }
        }

        // 3. Verify that the target branch belongs to this repository.
        if (targetBranch == null ||
                !targetBranch.getRepository().getId().equals(repositoryId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Target branch does not belong to this repository"
            );
        }

        // 4. No-op checkout does not change the working state.
        if (currentBranch.getId().equals(targetBranch.getId())) {
            int currentFileCount = repositoryFileDAO
                    .findByRepository_Id(repositoryId)
                    .size();

            return new CheckoutResponse(
                    repositoryId,
                    currentBranch.getId(),
                    currentBranch.getName(),
                    targetBranch.getId(),
                    targetBranch.getName(),
                    currentFileCount,
                    "Already on the requested branch"
            );
        }

        // 5. Refuse to discard staged or uncommitted changes.
        validateCleanWorkingState(repositoryId, currentBranch);

        // 6. Reconstruct the complete target branch file tree.
        Map<String, String> targetSnapshot =
                snapshotService.reconstructSnapshot(
                        repositoryId,
                        targetBranch.getHeadCommit() == null
                                ? null
                                : targetBranch.getHeadCommit().getId()
                );

        // 7. Validate every path and object before changing database rows.
        Map<String, Long> targetFileSizes = new HashMap<>();

        for (Map.Entry<String, String> entry : targetSnapshot.entrySet()) {

            String filePath = entry.getKey();
            String expectedHash = entry.getValue();

            validateFilePath(filePath);

            try {
                byte[] content = objectStorageService.retrieve(expectedHash);

                String actualHash = HashingEngine.hash(content);

                if (!actualHash.equals(expectedHash)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Object integrity check failed for: " + filePath
                    );
                }

                targetFileSizes.put(filePath, (long) content.length);

            } catch (IOException | IllegalArgumentException exception) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Target branch contains a missing or invalid object: "
                                + filePath,
                        exception
                );
            }
        }

        // 8. All validation has passed. Replace the complete file metadata.
        RepositoryEntity repository = workspace.getRepository();

        repositoryFileDAO.deleteByRepository_Id(repositoryId);

        // Ensure old rows are deleted before replacement rows are inserted.
        repositoryFileDAO.flush();

        List<RepositoryFile> restoredFiles = new ArrayList<>();

        for (Map.Entry<String, String> entry : targetSnapshot.entrySet()) {

            RepositoryFile restoredFile = new RepositoryFile();

            restoredFile.setRepository(repository);
            restoredFile.setFilePath(entry.getKey());
            restoredFile.setObjectHash(entry.getValue());
            restoredFile.setCommittedObjectHash(entry.getValue());
            restoredFile.setFileSize(targetFileSizes.get(entry.getKey()));

            restoredFiles.add(restoredFile);
        }

        if (!restoredFiles.isEmpty()) {
            repositoryFileDAO.saveAllAndFlush(restoredFiles);
        }

        // 9. Change the active branch only after file restoration is ready.
        workspace.setActiveBranch(targetBranch);
        workspaceDAO.saveAndFlush(workspace);

        return new CheckoutResponse(
                repositoryId,
                currentBranch.getId(),
                currentBranch.getName(),
                targetBranch.getId(),
                targetBranch.getName(),
                restoredFiles.size(),
                "Successfully checked out branch: " + targetBranch.getName()
        );
    }

    private void validateCleanWorkingState(
            UUID repositoryId,
            Branch activeBranch
    ) {

        // Staged changes must be committed or unstaged first.
        if (!stagingEntryDAO
                .findByRepository_IdOrderByStagedAtAsc(repositoryId)
                .isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot checkout: staged changes exist"
            );
        }

        // Reconstruct the complete active branch tree.
        Map<String, String> committedFiles =
                snapshotService.reconstructSnapshot(
                        repositoryId,
                        activeBranch.getHeadCommit() == null
                                ? null
                                : activeBranch.getHeadCommit().getId()
                );

        // Read the current repository metadata.
        Map<String, String> currentFiles = new HashMap<>();

        List<RepositoryFile> repositoryFiles =
                repositoryFileDAO
                        .findByRepository_IdOrderByFilePathAsc(repositoryId);

        for (RepositoryFile file : repositoryFiles) {
            currentFiles.put(
                    file.getFilePath(),
                    file.getObjectHash()
            );
        }

        // Exact path and hash comparison detects additions,
        // modifications, and missing files.
        if (!currentFiles.equals(committedFiles)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot checkout: uncommitted changes exist"
            );
        }
    }

    private void validateFilePath(String filePath) {

        if (filePath == null || filePath.isBlank() ||
                filePath.indexOf('\0') >= 0 ||
                filePath.contains("\\")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Target commit contains an invalid file path"
            );
        }

        try {
            Path path = Path.of(filePath);
            Path normalized = path.normalize();

            if (path.isAbsolute() ||
                    normalized.toString().isBlank() ||
                    normalized.toString().equals(".") ||
                    normalized.startsWith("..")) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Target commit contains an unsafe file path: "
                                + filePath
                );
            }

        } catch (InvalidPathException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Target commit contains an invalid file path: "
                            + filePath,
                    exception
            );
        }
    }

    private WorkspaceResponse toResponse(
            RepositoryWorkspace workspace
    ) {
        return new WorkspaceResponse(
                workspace.getId(),
                workspace.getRepository().getId(),
                workspace.getActiveBranch().getId(),
                workspace.getActiveBranch().getName(),
                workspace.getUpdatedAt()
        );
    }
}
