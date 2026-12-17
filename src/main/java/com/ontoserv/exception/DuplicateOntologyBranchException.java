package com.ontoserv.exception;

public class DuplicateOntologyBranchException extends RuntimeException {
    public DuplicateOntologyBranchException(String ontologyId, String branchId) {
        super("Ontology branch already exists: " + ontologyId + "/" + branchId);
    }
}
