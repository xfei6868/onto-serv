package com.ontoserv.dto;

public record SearchResult(
        String type,
        String id,
        String name,
        String description
) {}
