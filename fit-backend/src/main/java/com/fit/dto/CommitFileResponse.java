package com.fit.dto;

import java.util.UUID;

public record CommitFileResponse(
        UUID id,
        String filePath,
        String objectHash
) {}
