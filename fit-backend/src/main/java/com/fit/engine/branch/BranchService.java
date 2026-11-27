package com.fit.engine.branch;

import com.fit.dto.BranchResponse;
import com.fit.dto.CreateBranchRequest;
import com.fit.entity.Branch;
import com.fit.entity.Commit;
import com.fit.entity.RepositoryEntity;
import com.fit.repository.BranchDAO;
import com.fit.repository.CommitDAO;
import com.fit.repository.RepositoryDAO;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class BranchService {

    private final BranchDAO branchDAO;
    private final RepositoryDAO repositoryDAO;
    private final CommitDAO commitDAO;

    public BranchService(
        BranchDAO branchDAO,
        RepositoryDAO repositoryDAO,
        CommitDAO commitDAO
    ) {
        this.branchDAO = branchDAO;
        this.repositoryDAO = repositoryDAO;
        this.commitDAO = commitDAO;
    }

    @Transactional
    public BranchResponse createBranch(
        UUID repositoryId,
        CreateBranchRequest request
    ) {
        RepositoryEntity repository = repositoryDAO.findById(repositoryId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Repository not found"
            ));

        String name = request.name();

        validateBranchName(name);

        if (branchDAO.existsByRepository_IdAndName(repositoryId, name)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A branch with this name already exists"
            );
        }

        Commit startCommit = null;

        if (request.startCommitId() != null) {
            startCommit = commitDAO.findById(request.startCommitId())
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Starting commit not found"
                ));

            if (!startCommit.getRepository().getId().equals(repositoryId)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Starting commit does not belong to this repository"
                );
            }
        }

        Branch branch = new Branch();
        branch.setRepository(repository);
        branch.setName(name);
        branch.setHeadCommit(startCommit);
        branch.setDefaultBranch(false);

        Branch savedBranch = branchDAO.save(branch);

        return toResponse(savedBranch);
    }

    @Transactional(readOnly = true)
    public java.util.List<BranchResponse> getBranches(UUID repositoryId) {

        if (!repositoryDAO.existsById(repositoryId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Repository not found"
            );
        }

        return branchDAO
            .findByRepository_IdOrderByCreatedAtAsc(repositoryId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public BranchResponse initializeDefaultBranch(UUID repositoryId) {

        // Lock the repository row to serialize initialization requests.
        RepositoryEntity repository = repositoryDAO.findByIdForUpdate(repositoryId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Repository not found"
            ));

        // If a default branch already exists, return it unchanged.
        var existingDefault = branchDAO
            .findByRepository_IdAndDefaultBranchTrue(repositoryId);

        if (existingDefault.isPresent()) {
            return toResponse(existingDefault.get());
        }

        // Do not silently promote or overwrite an existing non-default main.
        if (branchDAO.existsByRepository_IdAndName(repositoryId, "main")) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A non-default branch named 'main' already exists"
            );
        }

        // Get the latest existing commit, if any.
        var commits = commitDAO
            .findByRepository_IdOrderByCreatedAtDesc(repositoryId);

        Commit latestCommit = commits.isEmpty() ? null : commits.get(0);

        // Create the default branch.
        Branch mainBranch = new Branch();
        mainBranch.setRepository(repository);
        mainBranch.setName("main");
        mainBranch.setHeadCommit(latestCommit);
        mainBranch.setDefaultBranch(true);

        Branch savedBranch = branchDAO.saveAndFlush(mainBranch);

        return toResponse(savedBranch);
    }

    private void validateBranchName(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Branch name is required"
            );
        }

        if (
            name.contains("..") ||
            name.contains("//") ||
            name.contains("@{") ||
            name.endsWith("/") ||
            name.endsWith(".") ||
            name.equals("@") ||
            name.contains("\\") ||
            name.contains(" ")
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid branch name"
            );
        }
    }

    private BranchResponse toResponse(Branch branch) {
        return new BranchResponse(
            branch.getId(),
            branch.getRepository().getId(),
            branch.getName(),
            branch.getHeadCommit() != null
                ? branch.getHeadCommit().getId()
                : null,
            branch.isDefaultBranch(),
            branch.getCreatedAt()
        );
    }
}
