package com.fit.dto;

import java.util.UUID;

public record CheckoutResponse(
        UUID repositoryId,
        UUID previousBranchId,
        String previousBranchName,
        UUID activeBranchId,
        String activeBranchName,
        int restoredFileCount,
        String message
) {
}
