package com.fit.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record StagingEntryResponse(
        UUID id,
        UUID repositoryId,
        String filePath,
        String objectHash,
        LocalDateTime stagedAt
) {}
