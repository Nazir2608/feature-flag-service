package com.nazir.featureflag.service;

import com.nazir.featureflag.config.KafkaConfig.FeatureFlagEventPublisher;
import com.nazir.featureflag.dto.RuleRequest;
import com.nazir.featureflag.entity.FeatureFlag;
import com.nazir.featureflag.entity.FeatureFlagRule;
import com.nazir.featureflag.event.FeatureFlagUpdatedEvent;
import com.nazir.featureflag.repository.FeatureFlagRepository;
import com.nazir.featureflag.repository.FeatureFlagRuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;

@Service
public class FeatureFlagRuleService {

    private static final Logger log =
            LoggerFactory.getLogger(FeatureFlagRuleService.class);

    private final FeatureFlagService featureFlagService;
    private final FeatureFlagRepository flagRepository;
    private final FeatureFlagRuleRepository ruleRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final FeatureFlagEventPublisher eventPublisher;

    public FeatureFlagRuleService(
            FeatureFlagService featureFlagService,
            FeatureFlagRepository flagRepository,
            FeatureFlagRuleRepository ruleRepository,
            RedisTemplate<String, String> redisTemplate,
            FeatureFlagEventPublisher eventPublisher) {

        this.featureFlagService = featureFlagService;
        this.flagRepository = flagRepository;
        this.ruleRepository = ruleRepository;
        this.redisTemplate = redisTemplate;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public FeatureFlagRule create(String flagKey, String environment, RuleRequest request) {
        FeatureFlag flag = featureFlagService.getRequired(flagKey, environment);

        FeatureFlagRule rule = new FeatureFlagRule();
        rule.setFeatureFlag(flag);
        rule.setAttribute(request.attribute().trim());
        rule.setOperator(request.operator());
        rule.setAttributeValue(request.attributeValue().trim());

        FeatureFlagRule savedRule = ruleRepository.saveAndFlush(rule);

        // Mark the feature configuration as changed.
        flag.markConfigurationChanged();

        // Flush triggers Hibernate's @Version increment.
        FeatureFlag updatedFlag = flagRepository.saveAndFlush(flag);

        // Cache invalidation and Kafka publication happen after commit.
        registerAfterCommit(updatedFlag);

        return savedRule;
    }

    @Transactional(readOnly = true)
    public List<FeatureFlagRule> findAll(String flagKey, String environment) {
        FeatureFlag flag = featureFlagService.getRequired(flagKey, environment);
        return ruleRepository.findAllByFeatureFlagId(flag.getId());
    }

    @Transactional
    public void delete(String flagKey, String environment, Long ruleId) {
        FeatureFlag flag = featureFlagService.getRequired(flagKey, environment);

        FeatureFlagRule rule = ruleRepository.findById(ruleId)
                .filter(existing ->
                        existing.getFeatureFlag().getId().equals(flag.getId()))
                .orElseThrow(() ->
                        new IllegalArgumentException("Targeting rule not found"));

        ruleRepository.delete(rule);
        ruleRepository.flush();

        // A rule deletion is also a configuration change.
        flag.markConfigurationChanged();

        FeatureFlag updatedFlag = flagRepository.saveAndFlush(flag);

        registerAfterCommit(updatedFlag);
    }

    private void registerAfterCommit(FeatureFlag flag) {

        long version = flag.getVersion() == null ? 0 : flag.getVersion();

        String flagKey = flag.getFlagKey();
        String environment = flag.getEnvironment();

        String cacheKey = "feature:" + environment + ":" + flagKey;

        FeatureFlagUpdatedEvent event =
                new FeatureFlagUpdatedEvent(
                        flagKey,
                        environment,
                        flag.isEnabled(),
                        flag.getRolloutPercentage(),
                        version,
                        Instant.now()
                );

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("No active transaction synchronization");
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        // 1. Invalidate stale Redis configuration.
                        try {
                            redisTemplate.delete(cacheKey);
                            log.info("Redis cache invalidated for flag {} in {}", flagKey, environment);
                        } catch (Exception exception) {
                            log.error("Redis invalidation failed for flag {}", flagKey, exception);
                        }

                        // 2. Publish Kafka event after database commit.
                        try {
                            eventPublisher.publish(event);
                            log.info("Feature flag update event published: {} version {}", flagKey, version);
                        } catch (Exception exception) {
                            log.error("Kafka event publication failed for flag {}", flagKey, exception);
                        }
                    }
                }
        );
    }
}