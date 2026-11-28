package com.fit.controller;

import com.fit.dto.FileStatusResponse;
import com.fit.engine.file.FileStatusService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repositoryId}/status")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class FileStatusController {

    private final FileStatusService statusService;

    public FileStatusController(FileStatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping
    public List<FileStatusResponse> getStatus(
            @PathVariable UUID repositoryId) {

        return statusService.getFileStatuses(repositoryId);
    }
}
