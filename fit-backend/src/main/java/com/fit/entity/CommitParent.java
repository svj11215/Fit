package com.fit.entity;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(
    name = "commit_parents",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_commit_parent_pair",
            columnNames = {"commit_id", "parent_commit_id"}
        )
    }
)
public class CommitParent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commit_id", nullable = false)
    private Commit commit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parent_commit_id", nullable = false)
    private Commit parentCommit;

    public UUID getId() {
        return id;
    }

    public Commit getCommit() {
        return commit;
    }

    public void setCommit(Commit commit) {
        this.commit = commit;
    }

    public Commit getParentCommit() {
        return parentCommit;
    }

    public void setParentCommit(Commit parentCommit) {
        this.parentCommit = parentCommit;
    }
}
