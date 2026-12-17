package com.ontoserv.entity;

import com.ontoserv.dto.PropertyBinding;
import com.ontoserv.enums.Cardinality;
import com.ontoserv.enums.Semantic;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "link_type")
public class LinkType {

    @Id
    @Column(length = 255)
    private String id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "source_object_type_id", nullable = false, length = 255)
    private String sourceObjectTypeId;

    @Column(name = "target_object_type_id", nullable = false, length = 255)
    private String targetObjectTypeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Cardinality cardinality = Cardinality.ONE_TO_MANY;

    @Column(name = "reverse_name", length = 255)
    private String reverseName;

    @Column(nullable = false)
    private boolean bidirectional = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Semantic semantic = Semantic.NONE;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "property_bindings", columnDefinition = "jsonb")
    private List<PropertyBinding> propertyBindings = new ArrayList<>();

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

    public LinkType() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSourceObjectTypeId() { return sourceObjectTypeId; }
    public void setSourceObjectTypeId(String sourceObjectTypeId) { this.sourceObjectTypeId = sourceObjectTypeId; }

    public String getTargetObjectTypeId() { return targetObjectTypeId; }
    public void setTargetObjectTypeId(String targetObjectTypeId) { this.targetObjectTypeId = targetObjectTypeId; }

    public Cardinality getCardinality() { return cardinality; }
    public void setCardinality(Cardinality cardinality) { this.cardinality = cardinality; }

    public String getReverseName() { return reverseName; }
    public void setReverseName(String reverseName) { this.reverseName = reverseName; }

    public boolean isBidirectional() { return bidirectional; }
    public void setBidirectional(boolean bidirectional) { this.bidirectional = bidirectional; }

    public Semantic getSemantic() { return semantic; }
    public void setSemantic(Semantic semantic) { this.semantic = semantic; }

    public List<PropertyBinding> getPropertyBindings() { return propertyBindings; }
    public void setPropertyBindings(List<PropertyBinding> propertyBindings) { this.propertyBindings = propertyBindings != null ? propertyBindings : new ArrayList<>(); }

    public String getOntologyId() { return ontologyId; }
    public void setOntologyId(String ontologyId) { this.ontologyId = ontologyId; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LinkType that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
