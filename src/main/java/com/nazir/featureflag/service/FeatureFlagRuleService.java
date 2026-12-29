package com.nazir.featureflag.service;

import com.nazir.featureflag.dto.RuleRequest;
import com.nazir.featureflag.entity.FeatureFlag;
import com.nazir.featureflag.entity.FeatureFlagRule;
import com.nazir.featureflag.repository.FeatureFlagRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FeatureFlagRuleService {

    private final FeatureFlagService featureFlagService;
    private final FeatureFlagRuleRepository ruleRepository;

    public FeatureFlagRuleService(FeatureFlagService featureFlagService, FeatureFlagRuleRepository ruleRepository) {
        this.featureFlagService = featureFlagService;
        this.ruleRepository = ruleRepository;
    }

    @Transactional
    public FeatureFlagRule create(String flagKey, String environment, RuleRequest request) {

        FeatureFlag flag = featureFlagService.getRequired(flagKey, environment);
        FeatureFlagRule rule = new FeatureFlagRule();
        rule.setFeatureFlag(flag);
        rule.setAttribute(request.attribute().trim());
        rule.setOperator(request.operator());
        rule.setAttributeValue(request.attributeValue().trim());

        return ruleRepository.save(rule);
    }

    @Transactional(readOnly = true)
    public List<FeatureFlagRule> findAll(String flagKey, String environment) {
        FeatureFlag flag = featureFlagService.getRequired(flagKey, environment);
        return ruleRepository.findAllByFeatureFlagId(flag.getId());
    }

    @Transactional
    public void delete(String flagKey, String environment, Long ruleId) {
        FeatureFlag flag = featureFlagService.getRequired(flagKey, environment);

        FeatureFlagRule rule = ruleRepository
                .findById(ruleId)
                .filter(existing -> existing.getFeatureFlag().getId().equals(flag.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Targeting rule not found"));

        ruleRepository.delete(rule);
    }
}