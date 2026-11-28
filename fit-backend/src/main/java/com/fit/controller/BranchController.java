package com.fit.controller;

import com.fit.dto.BranchResponse;
import com.fit.dto.CreateBranchRequest;
import com.fit.engine.branch.BranchService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repositoryId}/branches")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse createBranch(
        @PathVariable UUID repositoryId,
        @Valid @RequestBody CreateBranchRequest request
    ) {
        return branchService.createBranch(repositoryId, request);
    }

    @GetMapping
    public java.util.List<BranchResponse> getBranches(
        @PathVariable UUID repositoryId
    ) {
        return branchService.getBranches(repositoryId);
    }

    @PostMapping("/default")
    public BranchResponse initializeDefaultBranch(
        @PathVariable UUID repositoryId
    ) {
        return branchService.initializeDefaultBranch(repositoryId);
    }
}
