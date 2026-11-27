package com.fit.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record FileUploadResponse(
        UUID id,
        UUID repositoryId,
        String filePath,
        String objectHash,
        long fileSize,
        LocalDateTime createdAt
) {}
