package com.ontoserv.entity;

import com.ontoserv.dto.PropertyBinding;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "object_type")
public class ObjectType {

    @Id
    @Column(length = 255)
    private String id;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 100)
    private String icon;

    @Column(name = "icon_color", length = 32)
    private String iconColor;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "property_bindings", columnDefinition = "jsonb")
    private List<PropertyBinding> propertyBindings = new ArrayList<>();

    @Column(name = "primary_key", length = 255)
    private String primaryKey;

    @Column(name = "title_key", length = 255)
    private String titleKey;

    @Column(name = "project_path", length = 512)
    private String projectPath;

    @Column(length = 100)
    private String namespace;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> tags = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "implemented_interface_ids", columnDefinition = "jsonb")
    private List<String> implementedInterfaceIds = new ArrayList<>();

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

    public ObjectType() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getIconColor() { return iconColor; }
    public void setIconColor(String iconColor) { this.iconColor = iconColor; }

    public List<PropertyBinding> getPropertyBindings() { return propertyBindings; }
    public void setPropertyBindings(List<PropertyBinding> propertyBindings) { this.propertyBindings = propertyBindings != null ? propertyBindings : new ArrayList<>(); }

    public String getPrimaryKey() { return primaryKey; }
    public void setPrimaryKey(String primaryKey) { this.primaryKey = primaryKey; }

    public String getTitleKey() { return titleKey; }
    public void setTitleKey(String titleKey) { this.titleKey = titleKey; }

    public String getProjectPath() { return projectPath; }
    public void setProjectPath(String projectPath) { this.projectPath = projectPath; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags != null ? tags : new ArrayList<>(); }

    public List<String> getImplementedInterfaceIds() { return implementedInterfaceIds; }
    public void setImplementedInterfaceIds(List<String> implementedInterfaceIds) { this.implementedInterfaceIds = implementedInterfaceIds != null ? implementedInterfaceIds : new ArrayList<>(); }

    public String getOntologyId() { return ontologyId; }
    public void setOntologyId(String ontologyId) { this.ontologyId = ontologyId; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ObjectType that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
