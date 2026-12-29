package com.nazir.featureflag.controller;

import com.nazir.featureflag.dto.CreateFlagRequest;
import com.nazir.featureflag.dto.EvaluationResponse;
import com.nazir.featureflag.dto.RuleRequest;
import com.nazir.featureflag.dto.UpdateFlagRequest;
import com.nazir.featureflag.entity.FeatureFlag;
import com.nazir.featureflag.entity.FeatureFlagRule;
import com.nazir.featureflag.service.FeatureFlagRuleService;
import com.nazir.featureflag.service.FeatureFlagService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Validated
public class FeatureFlagController {

    private final FeatureFlagService featureFlagService;
    private final FeatureFlagRuleService ruleService;

    public FeatureFlagController(FeatureFlagService featureFlagService, FeatureFlagRuleService ruleService) {
        this.featureFlagService = featureFlagService;
        this.ruleService = ruleService;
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
    public FeatureFlag update(@PathVariable String flagKey, @RequestParam(defaultValue = "PROD") String environment, @Valid @RequestBody UpdateFlagRequest request) {
        return featureFlagService.update(flagKey, environment, request);
    }

    @PostMapping("/flags/evaluate")
    public EvaluationResponse evaluate(@RequestParam @NotBlank String flagKey, @RequestParam @NotBlank String userId, @RequestParam(defaultValue = "PROD") String environment, @RequestBody(required = false) Map<String, String> attributes) {
        return featureFlagService.evaluate(flagKey, userId, environment, attributes == null ? Map.of() : attributes);
    }

    @PostMapping("/admin/flags/{flagKey}/rules")
    @ResponseStatus(HttpStatus.CREATED)
    public FeatureFlagRule createRule(@PathVariable String flagKey, @RequestParam(defaultValue = "PROD") String environment, @Valid @RequestBody RuleRequest request) {
        return ruleService.create(flagKey, environment, request);
    }

    @GetMapping("/admin/flags/{flagKey}/rules")
    public List<FeatureFlagRule> getRules(@PathVariable String flagKey, @RequestParam(defaultValue = "PROD") String environment) {
        return ruleService.findAll(flagKey, environment);
    }

    @DeleteMapping("/admin/flags/{flagKey}/rules/{ruleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable String flagKey, @RequestParam(defaultValue = "PROD") String environment, @PathVariable Long ruleId) {
        ruleService.delete(flagKey, environment, ruleId);
    }
}
