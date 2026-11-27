package com.fit.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record CommitResponse(
        UUID id,
        UUID repositoryId,
        String message,
        LocalDateTime createdAt,
        int filesChanged
) {}
