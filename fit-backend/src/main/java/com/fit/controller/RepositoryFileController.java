package com.fit.controller;

import com.fit.dto.FileUploadResponse;
import com.fit.entity.RepositoryFile;
import com.fit.service.RepositoryFileService;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repositoryId}/files")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class RepositoryFileController {

    private final RepositoryFileService fileService;

    public RepositoryFileController(
            RepositoryFileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileUploadResponse uploadFile(
            @PathVariable UUID repositoryId,
            @RequestParam String filePath,
            @RequestParam MultipartFile file)
            throws IOException {

        return fileService.upload(repositoryId, filePath, file);
    }

    @GetMapping
    public List<RepositoryFile> getFiles(
            @PathVariable UUID repositoryId) {

        return fileService.getFiles(repositoryId);
    }
}
