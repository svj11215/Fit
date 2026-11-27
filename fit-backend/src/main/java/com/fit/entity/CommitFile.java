package com.fit.entity;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(
    name = "commit_files",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_commit_file_path",
            columnNames = {"commit_id", "file_path"}
        )
    }
)
public class CommitFile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commit_id", nullable = false)
    private Commit commit;

    @Column(name = "file_path", nullable = false, length = 1000)
    private String filePath;

    @Column(name = "object_hash", nullable = false, length = 64)
    private String objectHash;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Commit getCommit() {
        return commit;
    }

    public void setCommit(Commit commit) {
        this.commit = commit;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getObjectHash() {
        return objectHash;
    }

    public void setObjectHash(String objectHash) {
        this.objectHash = objectHash;
    }
}
