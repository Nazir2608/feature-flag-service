package com.nazir.featureflag.service;

import com.nazir.featureflag.entity.FeatureFlagRule;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class TargetingService {

    public boolean matches(List<FeatureFlagRule> rules, Map<String, String> attributes) {

        if (rules == null || rules.isEmpty()) {
            return true;
        }

        if (attributes == null) {
            return false;
        }

        return rules.stream().allMatch(rule -> {

            String actual = attributes.get(rule.getAttribute());

            if (actual == null) {
                return false;
            }

            String expected = rule.getAttributeValue();

            return switch (rule.getOperator()) {

                case EQUALS -> actual.trim().equalsIgnoreCase(expected.trim());

                case NOT_EQUALS -> !actual.trim().equalsIgnoreCase(expected.trim());

                case IN -> csvContains(expected, actual);

                case NOT_IN -> !csvContains(expected, actual);
            };
        });
    }

    private boolean csvContains(String csv, String actual) {

        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .anyMatch(value ->
                        value.equalsIgnoreCase(actual.trim()));
    }
}