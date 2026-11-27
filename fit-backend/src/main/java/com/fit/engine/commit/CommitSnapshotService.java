package com.fit.engine.commit;

import com.fit.entity.Commit;
import com.fit.entity.CommitFile;
import com.fit.entity.CommitParent;
import com.fit.repository.CommitDAO;
import com.fit.repository.CommitFileDAO;
import com.fit.repository.CommitParentDAO;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class CommitSnapshotService {

    private final CommitDAO commitDAO;
    private final CommitFileDAO commitFileDAO;
    private final CommitParentDAO commitParentDAO;

    public CommitSnapshotService(
            CommitDAO commitDAO,
            CommitFileDAO commitFileDAO,
            CommitParentDAO commitParentDAO
    ) {
        this.commitDAO = commitDAO;
        this.commitFileDAO = commitFileDAO;
        this.commitParentDAO = commitParentDAO;
    }

    /**
     * Reconstructs the complete file tree represented by a commit.
     *
     * Current model:
     * - Each commit records only changed files.
     * - Each commit has at most one parent.
     * - Later commits replace earlier versions of the same file path.
     * - File deletions are not yet represented.
     *
     * @param repositoryId repository that owns the commit history
     * @param headCommitId HEAD commit to reconstruct
     * @return complete file path -> object hash mapping
     */
    @Transactional(readOnly = true)
    public Map<String, String> reconstructSnapshot(
            UUID repositoryId,
            UUID headCommitId
    ) {

        if (repositoryId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Repository ID is required"
            );
        }

        // An empty branch has an empty file tree.
        if (headCommitId == null) {
            return new LinkedHashMap<>();
        }

        // Store commits from HEAD backwards to the root.
        List<Commit> history = new ArrayList<>();

        // Detect accidental cycles in the parent chain.
        Set<UUID> visitedCommitIds = new HashSet<>();

        UUID currentCommitId = headCommitId;

        while (currentCommitId != null) {

            // A repeated commit means the history is corrupted.
            if (!visitedCommitIds.add(currentCommitId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Commit history contains a cycle"
                );
            }

            UUID lookupCommitId = currentCommitId;

            Commit currentCommit = commitDAO
                    .findById(lookupCommitId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Commit history references a missing commit: "
                                    + lookupCommitId
                    ));

            // Every commit in the chain must belong to this repository.
            if (!currentCommit.getRepository()
                    .getId().equals(repositoryId)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Commit history contains a commit from another repository"
                );
            }

            history.add(currentCommit);

            // Retrieve this commit's parent relationships.
            List<CommitParent> parents =
                    commitParentDAO.findByCommit_IdOrderByIdAsc(
                            currentCommitId
                    );

            // FIT currently supports linear, single-parent history.
            if (parents.size() > 1) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Multiple parents detected. Merge history is not "
                                + "supported by snapshot reconstruction yet."
                );
            }

            if (parents.isEmpty()) {
                // Root commit reached.
                currentCommitId = null;
            } else {
                Commit parentCommit = parents.get(0).getParentCommit();

                if (parentCommit == null ||
                        parentCommit.getId() == null) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Commit history contains an invalid parent reference"
                    );
                }

                currentCommitId = parentCommit.getId();
            }
        }

        // We collected HEAD -> root.
        // Reverse to process root -> HEAD.
        Collections.reverse(history);

        // LinkedHashMap provides deterministic insertion order.
        Map<String, String> completeSnapshot = new LinkedHashMap<>();

        for (Commit commit : history) {

            List<CommitFile> changedFiles =
                    commitFileDAO.findByCommit_IdOrderByFilePathAsc(
                            commit.getId()
                    );

            for (CommitFile changedFile : changedFiles) {

                String filePath = changedFile.getFilePath();
                String objectHash = changedFile.getObjectHash();

                if (filePath == null || filePath.isBlank()) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Commit contains an invalid file path"
                    );
                }

                if (objectHash == null || objectHash.isBlank()) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Commit contains an invalid object hash for: "
                                    + filePath
                    );
                }

                // A later commit replaces the earlier version
                // of the same file path.
                completeSnapshot.put(filePath, objectHash);
            }
        }

        return completeSnapshot;
    }
}
