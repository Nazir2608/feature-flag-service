package com.nazir.featureflag.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFlagRequest(
        @NotBlank @Size(max = 150) String flagKey,
        @Size(max = 500) String description,
        boolean enabled,
        @Min(0) @Max(100) int rolloutPercentage,
        @NotBlank @Size(max = 30) String environment,
        @Size(max = 100) String createdBy
) {}
