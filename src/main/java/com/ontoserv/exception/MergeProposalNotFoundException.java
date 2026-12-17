package com.ontoserv.exception;

public class MergeProposalNotFoundException extends RuntimeException {
    public MergeProposalNotFoundException(Long id) {
        super("Merge proposal not found: " + id);
    }
}
