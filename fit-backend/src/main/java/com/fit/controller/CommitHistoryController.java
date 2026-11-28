package com.fit.controller;

import com.fit.dto.CommitResponse;
import com.fit.dto.CommitDetailResponse;
import com.fit.dto.CommitFileResponse;
import com.fit.engine.commit.CommitService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repositoryId}/commits")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class CommitHistoryController {

    private final CommitService commitService;

    public CommitHistoryController(CommitService commitService) {
        this.commitService = commitService;
    }

    // Retrieve all commits in a repository
    @GetMapping
    public List<CommitResponse> getCommitHistory(
            @PathVariable UUID repositoryId) {

        return commitService.getCommitHistory(repositoryId);
    }

    // Retrieve one commit with its complete snapshot
    @GetMapping("/{commitId}")
    public CommitDetailResponse getCommitDetails(
            @PathVariable UUID repositoryId,
            @PathVariable UUID commitId) {

        return commitService.getCommitDetails(
                repositoryId,
                commitId
        );
    }

    // Retrieve files belonging to one commit
    @GetMapping("/{commitId}/files")
    public List<CommitFileResponse> getCommitFiles(
            @PathVariable UUID repositoryId,
            @PathVariable UUID commitId) {

        return commitService.getCommitFiles(
                repositoryId,
                commitId
        );
    }
}
