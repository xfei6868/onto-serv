package com.ontoserv.service;

import com.ontoserv.dto.StatsResponse;

public interface StatsService {
    StatsResponse getStats(String ontologyId);
}
