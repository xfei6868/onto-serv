package com.ontoserv.dto;

import java.util.List;

public record ObjectTypeLinksResponse(
        String objectTypeId,
        List<LinkTypeResponse> incoming,
        List<LinkTypeResponse> outgoing
) {}
