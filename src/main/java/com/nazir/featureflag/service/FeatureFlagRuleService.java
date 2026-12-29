
package com.nazir.featureflag.service;

import com.nazir.featureflag.dto.RuleRequest;
import com.nazir.featureflag.entity.FeatureFlag;
import com.nazir.featureflag.entity.FeatureFlagRule;
import com.nazir.featureflag.event.FeatureFlagUpdatedEvent;
import com.nazir.featureflag.outbox.OutboxService;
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

    private static final Logger log = LoggerFactory.getLogger(FeatureFlagRuleService.class);

    private final FeatureFlagService featureFlagService;
    private final FeatureFlagRepository flagRepository;
    private final FeatureFlagRuleRepository ruleRepository;
    private final OutboxService outboxService;
    private final RedisTemplate<String, String> redisTemplate;

    public FeatureFlagRuleService(
            FeatureFlagService featureFlagService,
            FeatureFlagRepository flagRepository,
            FeatureFlagRuleRepository ruleRepository,
            OutboxService outboxService,
            RedisTemplate<String, String> redisTemplate) {

        this.featureFlagService = featureFlagService;
        this.flagRepository = flagRepository;
        this.ruleRepository = ruleRepository;
        this.outboxService = outboxService;
        this.redisTemplate = redisTemplate;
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

        // Mark configuration as changed.
        flag.markConfigurationChanged();

        // Trigger Hibernate @Version increment.
        FeatureFlag updatedFlag = flagRepository.saveAndFlush(flag);

        // Persist event in the SAME database transaction.
        saveOutboxEvent(updatedFlag);

        // Redis invalidation happens only after successful commit.
        registerRedisInvalidation(updatedFlag);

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

        // Rule deletion also changes the configuration.
        flag.markConfigurationChanged();

        FeatureFlag updatedFlag = flagRepository.saveAndFlush(flag);

        // Persist event in the SAME database transaction.
        saveOutboxEvent(updatedFlag);

        registerRedisInvalidation(updatedFlag);
    }

    private void saveOutboxEvent(FeatureFlag flag) {

        long version = flag.getVersion() == null ? 0 : flag.getVersion();

        FeatureFlagUpdatedEvent event =
                new FeatureFlagUpdatedEvent(
                        flag.getFlagKey(),
                        flag.getEnvironment(),
                        flag.isEnabled(),
                        flag.getRolloutPercentage(),
                        version,
                        Instant.now()
                );

        outboxService.saveFeatureFlagEvent(event);

        log.info("Outbox event saved for flag {} version {}", flag.getFlagKey(), version);
    }

    private void registerRedisInvalidation(FeatureFlag flag) {

        String flagKey = flag.getFlagKey();
        String environment = flag.getEnvironment();

        String cacheKey = "feature:" + environment + ":" + flagKey;

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("No active transaction synchronization");
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        try {
                            redisTemplate.delete(cacheKey);

                            log.info("Redis cache invalidated for flag {} in {}", flagKey, environment);

                        } catch (Exception exception) {
                            log.error("Redis invalidation failed for flag {}", flagKey, exception);
                        }
                    }
                }
        );
    }
}
