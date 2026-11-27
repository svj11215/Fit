package com.fit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StageFileRequest(

        @NotBlank(message = "File path is required")
        @Size(max = 1000, message = "File path is too long")
        String filePath

) {}
