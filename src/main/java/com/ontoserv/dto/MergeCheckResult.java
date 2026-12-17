package com.ontoserv.dto;

public record MergeCheckResult(
        String id,
        String label,
        String status,
        String detail
) {}
