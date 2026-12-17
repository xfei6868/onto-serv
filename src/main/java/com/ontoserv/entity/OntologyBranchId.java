package com.ontoserv.entity;

import java.io.Serializable;
import java.util.Objects;

public class OntologyBranchId implements Serializable {
    private String id;
    private String ontologyId;

    public OntologyBranchId() {}

    public OntologyBranchId(String ontologyId, String id) {
        this.ontologyId = ontologyId;
        this.id = id;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getOntologyId() { return ontologyId; }
    public void setOntologyId(String ontologyId) { this.ontologyId = ontologyId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OntologyBranchId that)) return false;
        return Objects.equals(id, that.id) && Objects.equals(ontologyId, that.ontologyId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ontologyId);
    }
}
