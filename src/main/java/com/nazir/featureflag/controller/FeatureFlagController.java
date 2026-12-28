package com.nazir.featureflag.controller;

import com.nazir.featureflag.dto.CreateFlagRequest;
import com.nazir.featureflag.dto.EvaluationResponse;
import com.nazir.featureflag.dto.UpdateFlagRequest;
import com.nazir.featureflag.entity.FeatureFlag;
import com.nazir.featureflag.service.FeatureFlagService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Validated
public class FeatureFlagController {

    private final FeatureFlagService featureFlagService;

    public FeatureFlagController(FeatureFlagService featureFlagService) {
        this.featureFlagService = featureFlagService;
    }

    @PostMapping("/admin/flags")
    @ResponseStatus(HttpStatus.CREATED)
    public FeatureFlag create(@Valid @RequestBody CreateFlagRequest request) {
        return featureFlagService.create(request);
    }

    @GetMapping("/admin/flags")
    public List<FeatureFlag> findAll(@RequestParam(defaultValue = "PROD") String environment) {
        return featureFlagService.findAll(environment);
    }

    @GetMapping("/admin/flags/{flagKey}")
    public FeatureFlag get(@PathVariable String flagKey, @RequestParam(defaultValue = "PROD") String environment) {
        return featureFlagService.getRequired(flagKey, environment);
    }

    @PutMapping("/admin/flags/{flagKey}")
    public FeatureFlag update(
            @PathVariable String flagKey,
            @RequestParam(defaultValue = "PROD") String environment,
            @Valid @RequestBody UpdateFlagRequest request) {
        return featureFlagService.update(flagKey, environment, request);
    }

    @PostMapping("/flags/evaluate")
    public EvaluationResponse evaluate(
            @RequestParam @NotBlank String flagKey,
            @RequestParam @NotBlank String userId,
            @RequestParam(defaultValue = "PROD") String environment) {
        return featureFlagService.evaluate(flagKey, userId, environment);
    }
}
