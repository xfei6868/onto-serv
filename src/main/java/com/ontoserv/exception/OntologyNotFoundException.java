package com.ontoserv.exception;

public class OntologyNotFoundException extends RuntimeException {
    private final String ontologyId;

    public OntologyNotFoundException(String ontologyId) {
        super("Ontology with id '" + ontologyId + "' not found");
        this.ontologyId = ontologyId;
    }

    public String getOntologyId() { return ontologyId; }
}
