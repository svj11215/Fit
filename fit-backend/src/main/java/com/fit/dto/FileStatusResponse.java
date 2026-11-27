package com.fit.dto;

import com.fit.engine.model.FileStatus;

import java.util.UUID;

public record FileStatusResponse(
        UUID fileId,
        String filePath,
        String currentHash,
        String committedHash,
        FileStatus status
) {}
