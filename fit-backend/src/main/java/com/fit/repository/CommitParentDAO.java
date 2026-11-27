package com.fit.repository;

import com.fit.entity.CommitParent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommitParentDAO
        extends JpaRepository<CommitParent, UUID> {

    List<CommitParent> findByCommit_Id(UUID commitId);

    List<CommitParent> findByCommit_IdOrderByIdAsc(UUID commitId);

    boolean existsByCommit_IdAndParentCommit_Id(
        UUID commitId,
        UUID parentCommitId
    );
}
