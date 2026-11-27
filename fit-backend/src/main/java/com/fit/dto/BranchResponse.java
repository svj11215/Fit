package com.fit.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record BranchResponse(
    UUID id,
    UUID repositoryId,
    String name,
    UUID headCommitId,
    boolean defaultBranch,
    LocalDateTime createdAt
) {}
