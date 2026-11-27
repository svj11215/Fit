package com.fit.service;

import com.fit.entity.RepositoryEntity;
import com.fit.repository.RepositoryDAO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RepositoryService {

    private final RepositoryDAO repositoryDAO;

    public RepositoryService(RepositoryDAO repositoryDAO) {
        this.repositoryDAO = repositoryDAO;
    }

    public RepositoryEntity create(RepositoryEntity repository) {
        return repositoryDAO.save(repository);
    }

    public List<RepositoryEntity> findAll() {
        return repositoryDAO.findAll();
    }
}

