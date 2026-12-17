package com.ontoserv.entity;

import com.ontoserv.dto.OntologyExport;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "ontology_branch")
@IdClass(OntologyBranchId.class)
public class OntologyBranch {

    @Id
    @Column(length = 255)
    private String id;

    @Id
    @Column(name = "ontology_id", length = 255)
    private String ontologyId;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "base_branch_id", length = 255)
    private String baseBranchId;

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

    public OntologyBranch() {}

    public OntologyBranch(String ontologyId, String id, String displayName, String description,
                          String baseBranchId, OntologyExport draftData) {
        this.ontologyId = ontologyId;
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.baseBranchId = baseBranchId;
        this.draftData = draftData != null ? draftData : new OntologyExport();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getOntologyId() { return ontologyId; }
    public void setOntologyId(String ontologyId) { this.ontologyId = ontologyId; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getBaseBranchId() { return baseBranchId; }
    public void setBaseBranchId(String baseBranchId) { this.baseBranchId = baseBranchId; }

    public OntologyExport getDraftData() { return draftData; }
    public void setDraftData(OntologyExport draftData) { this.draftData = draftData != null ? draftData : new OntologyExport(); }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OntologyBranch that)) return false;
        return Objects.equals(id, that.id) && Objects.equals(ontologyId, that.ontologyId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ontologyId);
    }
}
