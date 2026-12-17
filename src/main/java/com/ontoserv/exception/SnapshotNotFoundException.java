package com.ontoserv.exception;

public class SnapshotNotFoundException extends RuntimeException {
    private final Long id;

    public SnapshotNotFoundException(Long id) {
        super("Snapshot '" + id + "' not found");
        this.id = id;
    }

    public Long getSnapshotId() { return id; }
}
