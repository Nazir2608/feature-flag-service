package com.nazir.featureflag.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateFlagRequest(
        @Size(max = 500) String description,
        Boolean enabled,
        @Min(0) @Max(100) Integer rolloutPercentage,
        @Size(max = 100) String updatedBy
) {}
