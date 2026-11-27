package com.fit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateBranchRequest(

    @NotBlank(message = "Branch name is required")
    @Size(max = 255, message = "Branch name cannot exceed 255 characters")
    @Pattern(
        regexp = "^[A-Za-z0-9][A-Za-z0-9._/-]*$",
        message = "Branch name contains invalid characters"
    )
    String name,

    UUID startCommitId

) {}
