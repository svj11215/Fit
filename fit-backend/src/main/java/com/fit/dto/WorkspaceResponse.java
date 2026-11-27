package com.fit.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record WorkspaceResponse(
        UUID id,
        UUID repositoryId,
        UUID activeBranchId,
        String activeBranchName,
        LocalDateTime updatedAt
) {
}
