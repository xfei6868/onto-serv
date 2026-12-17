package com.ontoserv.entity;

import com.ontoserv.dto.MergeCheckResult;
import com.ontoserv.dto.OntologyExport;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ontology_merge_proposal")
public class OntologyMergeProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ontology_id", nullable = false, length = 255)
    private String ontologyId;

    @Column(name = "source_branch_id", nullable = false, length = 255)
    private String sourceBranchId;

    @Column(name = "target_branch_id", nullable = false, length = 255)
    private String targetBranchId = "master";

    @Column(nullable = false, length = 32)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String message;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<MergeCheckResult> checks = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "draft_data", nullable = false, columnDefinition = "jsonb")
    private OntologyExport draftData = new OntologyExport();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOntologyId() { return ontologyId; }
    public void setOntologyId(String ontologyId) { this.ontologyId = ontologyId; }

    public String getSourceBranchId() { return sourceBranchId; }
    public void setSourceBranchId(String sourceBranchId) { this.sourceBranchId = sourceBranchId; }

    public String getTargetBranchId() { return targetBranchId; }
    public void setTargetBranchId(String targetBranchId) { this.targetBranchId = targetBranchId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<MergeCheckResult> getChecks() { return checks; }
    public void setChecks(List<MergeCheckResult> checks) { this.checks = checks != null ? checks : new ArrayList<>(); }

    public OntologyExport getDraftData() { return draftData; }
    public void setDraftData(OntologyExport draftData) { this.draftData = draftData != null ? draftData : new OntologyExport(); }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
