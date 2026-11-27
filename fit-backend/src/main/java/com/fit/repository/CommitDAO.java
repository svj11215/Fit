package com.fit.repository;

import com.fit.entity.Commit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommitDAO extends JpaRepository<Commit, UUID> {

    List<Commit> findByRepository_IdOrderByCreatedAtDesc(
            UUID repositoryId
    );
}
