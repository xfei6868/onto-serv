package com.ontoserv.dto;

public record StatsResponse(
        long propertyCount,
        long interfaceCount,
        long objectTypeCount,
        long linkTypeCount,
        long actionTypeCount
) {}
