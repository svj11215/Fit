package com.fit.controller;

import com.fit.dto.CheckoutResponse;
import com.fit.dto.WorkspaceResponse;
import com.fit.engine.branch.RepositoryWorkspaceService;

import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repositoryId}/workspace")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class RepositoryWorkspaceController {

    private final RepositoryWorkspaceService workspaceService;

    public RepositoryWorkspaceController(
            RepositoryWorkspaceService workspaceService
    ) {
        this.workspaceService = workspaceService;
    }

    @PostMapping("/initialize")
    public WorkspaceResponse initializeWorkspace(
            @PathVariable UUID repositoryId
    ) {
        return workspaceService.initializeWorkspace(repositoryId);
    }

    @GetMapping
    public WorkspaceResponse getWorkspace(
            @PathVariable UUID repositoryId
    ) {
        return workspaceService.getWorkspace(repositoryId);
    }

    @PostMapping("/checkout/{branchId}")
    public CheckoutResponse checkout(
            @PathVariable UUID repositoryId,
            @PathVariable UUID branchId
    ) {
        return workspaceService.checkout(repositoryId, branchId);
    }

    @PostMapping("/switch-preserving-staged/{branchId}")
    public WorkspaceResponse switchBranchPreservingStagedChanges(
            @PathVariable UUID repositoryId,
            @PathVariable UUID branchId) {

        return workspaceService.switchBranchPreservingStagedChanges(
                repositoryId,
                branchId
        );
    }
}
