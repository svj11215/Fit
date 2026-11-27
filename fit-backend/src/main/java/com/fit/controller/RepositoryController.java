package com.fit.controller;

import com.fit.entity.RepositoryEntity;
import com.fit.service.RepositoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/repositories")
@CrossOrigin(origins = "http://localhost:5173")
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

