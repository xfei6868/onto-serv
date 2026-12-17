package com.ontoserv.controller;

import com.ontoserv.dto.StatsResponse;
import com.ontoserv.service.StatsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/stats")
    public ResponseEntity<StatsResponse> getStats(@PathVariable String ontologyId) {
        return ResponseEntity.ok(statsService.getStats(ontologyId));
    }
}
