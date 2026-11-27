package com.fit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateCommitRequest(

    @NotBlank(message = "Commit message is required")
    @Size(max = 1000, message = "Commit message cannot exceed 1000 characters")
    String message,

    @NotNull(message = "Branch ID is required")
    UUID branchId

) {}
