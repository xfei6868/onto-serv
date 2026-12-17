package com.ontoserv.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "interface_def")
public class InterfaceDef {

    @Id
    @Column(length = 255)
    private String id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "parent_interface_id", length = 255)
    private String parentInterfaceId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "required_property_ids", columnDefinition = "jsonb")
    private List<String> requiredPropertyIds = new ArrayList<>();

    @Column(name = "ref_count", nullable = false)
    private int refCount = 0;

    @Column(name = "ontology_id", nullable = false, length = 255)
    private String ontologyId;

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

    public InterfaceDef() {}

    public InterfaceDef(String id, String name, String description, String parentInterfaceId, List<String> requiredPropertyIds) {
        this(id, name, description, parentInterfaceId, requiredPropertyIds, "default");
    }

    public InterfaceDef(String id, String name, String description, String parentInterfaceId, List<String> requiredPropertyIds, String ontologyId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.parentInterfaceId = parentInterfaceId;
        this.requiredPropertyIds = requiredPropertyIds != null ? requiredPropertyIds : new ArrayList<>();
        this.ontologyId = ontologyId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getParentInterfaceId() { return parentInterfaceId; }
    public void setParentInterfaceId(String parentInterfaceId) { this.parentInterfaceId = parentInterfaceId; }

    public List<String> getRequiredPropertyIds() { return requiredPropertyIds; }
    public void setRequiredPropertyIds(List<String> requiredPropertyIds) { this.requiredPropertyIds = requiredPropertyIds; }

    public int getRefCount() { return refCount; }
    public void setRefCount(int refCount) { this.refCount = refCount; }

    public String getOntologyId() { return ontologyId; }
    public void setOntologyId(String ontologyId) { this.ontologyId = ontologyId; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof InterfaceDef that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
