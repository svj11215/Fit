package com.fit.repository;

import com.fit.entity.CommitFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommitFileDAO
        extends JpaRepository<CommitFile, UUID> {

    List<CommitFile> findByCommit_IdOrderByFilePathAsc(
            UUID commitId
    );
}
