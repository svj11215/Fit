package com.fit.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "repository_workspaces",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_workspace_repository",
            columnNames = {"repository_id"}
        )
    }
)
public class RepositoryWorkspace {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repository_id", nullable = false)
    private RepositoryEntity repository;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "active_branch_id", nullable = false)
    private Branch activeBranch;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public RepositoryEntity getRepository() {
        return repository;
    }

    public void setRepository(RepositoryEntity repository) {
        this.repository = repository;
    }

    public Branch getActiveBranch() {
        return activeBranch;
    }

    public void setActiveBranch(Branch activeBranch) {
        this.activeBranch = activeBranch;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
