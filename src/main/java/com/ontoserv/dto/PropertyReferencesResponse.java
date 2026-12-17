package com.ontoserv.dto;

import java.util.List;

public record PropertyReferencesResponse(String propertyId, List<ReferenceEntry> referencedBy) {}
