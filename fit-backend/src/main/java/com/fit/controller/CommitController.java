package com.fit.controller;

import com.fit.dto.CommitResponse;
import com.fit.dto.CreateCommitRequest;
import com.fit.engine.commit.CommitService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repositoryId}/commits")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class CommitController {

    private final CommitService commitService;

    public CommitController(CommitService commitService) {
        this.commitService = commitService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommitResponse createCommit(
            @PathVariable UUID repositoryId,
            @Valid @RequestBody CreateCommitRequest request) {

        return commitService.createCommit(
                repositoryId,
                request
        );
    }
}
