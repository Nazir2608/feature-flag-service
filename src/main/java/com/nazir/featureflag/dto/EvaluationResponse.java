package com.nazir.featureflag.dto;

public record EvaluationResponse(
        String flagKey,
        boolean enabled,
        String reason,
        String environment,
        long configurationVersion
) {}
