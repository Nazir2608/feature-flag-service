package com.nazir.featureflag.service;

import com.nazir.featureflag.entity.FeatureFlagRule;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class TargetingService {

    /**
     * Starter rule evaluator. Rules are combined with AND semantics.
     * Extend this deliberately when adding OR groups, numeric comparisons,
     * semantic versions, and nested targeting expressions.
     */
    public boolean matches(List<FeatureFlagRule> rules, Map<String, String> attributes) {
        if (rules == null || rules.isEmpty()) {
            return true;
        }

        return rules.stream().allMatch(rule -> {
            String actual = attributes.get(rule.getAttribute());
            if (actual == null) return false;

            return switch (rule.getOperator()) {
                case EQUALS -> actual.equalsIgnoreCase(rule.getAttributeValue());
                case NOT_EQUALS -> !actual.equalsIgnoreCase(rule.getAttributeValue());
                case IN -> csvContains(rule.getAttributeValue(), actual);
                case NOT_IN -> !csvContains(rule.getAttributeValue(), actual);
            };
        });
    }

    private boolean csvContains(String csv, String actual) {
        return List.of(csv.split(",")).stream()
                .map(String::trim)
                .anyMatch(value -> value.equalsIgnoreCase(actual));
    }
}
