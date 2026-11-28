package com.fit.controller;

import com.fit.entity.RepositoryEntity;
import com.fit.service.RepositoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/repositories")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://fit-iota-mocha.vercel.app",
    "https://fit-bommbmpqw-extrasvj123-1227s-projects.vercel.app"
})
public class RepositoryController {

    private final RepositoryService repositoryService;

    public RepositoryController(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    @PostMapping
    public RepositoryEntity create(
            @RequestBody RepositoryEntity repository) {
        return repositoryService.create(repository);
    }

    @GetMapping
    public List<RepositoryEntity> getAll() {
        return repositoryService.findAll();
    }
}

