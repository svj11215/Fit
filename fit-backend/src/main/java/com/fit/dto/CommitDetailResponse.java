package com.fit.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record CommitDetailResponse(
        UUID id,
        UUID repositoryId,
        String message,
        LocalDateTime createdAt,
        int filesChanged,
        List<CommitFileResponse> files
) {}
