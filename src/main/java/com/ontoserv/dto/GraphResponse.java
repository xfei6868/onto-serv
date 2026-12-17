package com.ontoserv.dto;

import java.util.List;

public record GraphResponse(
        List<ObjectTypeResponse> objectTypes,
        List<LinkTypeResponse> linkTypes,
        List<ActionTypeResponse> actionTypes
) {}
