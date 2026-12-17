package com.ontoserv.service;

import com.ontoserv.dto.CreateSnapshotRequest;
import com.ontoserv.dto.SnapshotResponse;

import java.util.List;

public interface SnapshotService {
    SnapshotResponse createSnapshot(String ontologyId, CreateSnapshotRequest request);
    SnapshotResponse getSnapshot(String ontologyId, Long id);
    List<SnapshotResponse> listSnapshots(String ontologyId);
}
