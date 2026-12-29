package com.nazir.featureflag.dto;

import com.nazir.featureflag.entity.FeatureFlagRule.RuleOperator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RuleRequest(

        @NotBlank
        @Size(max = 100)
        String attribute,

        @NotNull
        RuleOperator operator,

        @NotBlank
        @Size(max = 500)
        String attributeValue

) {}