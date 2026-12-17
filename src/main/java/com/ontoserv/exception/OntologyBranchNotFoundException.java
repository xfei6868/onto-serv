package com.ontoserv.exception;

public class OntologyBranchNotFoundException extends RuntimeException {
    public OntologyBranchNotFoundException(String ontologyId, String branchId) {
        super("Ontology branch not found: " + ontologyId + "/" + branchId);
    }
}
