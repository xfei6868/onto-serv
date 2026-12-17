package com.ontoserv.exception;

public class DuplicateOntologyException extends RuntimeException {
    private final String ontologyId;

    public DuplicateOntologyException(String ontologyId) {
        super("Ontology with id '" + ontologyId + "' already exists");
        this.ontologyId = ontologyId;
    }

    public String getOntologyId() { return ontologyId; }
}
