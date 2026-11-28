package com.fit.controller;

import com.fit.dto.StageFileRequest;
import com.fit.dto.StagingEntryResponse;
import com.fit.engine.staging.StagingService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repositoryId}/staging")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class StagingController {

    private final StagingService stagingService;

    public StagingController(StagingService stagingService) {
        this.stagingService = stagingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StagingEntryResponse stageFile(
            @PathVariable UUID repositoryId,
            @Valid @RequestBody StageFileRequest request) {

        return stagingService.stageFile(
                repositoryId,
                request.filePath()
        );
    }

    @GetMapping
    public List<StagingEntryResponse> getStagedFiles(
            @PathVariable UUID repositoryId) {

        return stagingService.getStagedFiles(repositoryId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unstageFile(
            @PathVariable UUID repositoryId,
            @RequestParam String filePath) {

        stagingService.unstageFile(repositoryId, filePath);
    }
}
