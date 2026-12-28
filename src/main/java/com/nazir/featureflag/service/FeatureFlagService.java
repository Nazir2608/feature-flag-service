package com.nazir.featureflag.service;

import com.nazir.featureflag.config.KafkaConfig.FeatureFlagEventPublisher;
import com.nazir.featureflag.dto.CreateFlagRequest;
import com.nazir.featureflag.dto.EvaluationResponse;
import com.nazir.featureflag.dto.UpdateFlagRequest;
import com.nazir.featureflag.entity.FeatureFlag;
import com.nazir.featureflag.event.FeatureFlagUpdatedEvent;
import com.nazir.featureflag.repository.FeatureFlagRepository;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class FeatureFlagService {

    private final FeatureFlagRepository flagRepository;
    private final RolloutService rolloutService;
    private final AuditService auditService;
    private final RedisTemplate<String, String> redisTemplate;
    private final FeatureFlagEventPublisher eventPublisher;

    public FeatureFlagService(FeatureFlagRepository flagRepository,
                              RolloutService rolloutService,
                              AuditService auditService,
                              RedisTemplate<String, String> redisTemplate,
                              FeatureFlagEventPublisher eventPublisher) {
        this.flagRepository = flagRepository;
        this.rolloutService = rolloutService;
        this.auditService = auditService;
        this.redisTemplate = redisTemplate;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public FeatureFlag create(CreateFlagRequest request) {
        validatePercentage(request.rolloutPercentage());

        if (flagRepository.existsByFlagKeyAndEnvironment(
                request.flagKey(), request.environment())) {
            throw new IllegalArgumentException("Flag already exists for this environment");
        }

        FeatureFlag flag = new FeatureFlag();
        flag.setFlagKey(request.flagKey());
        flag.setDescription(request.description());
        flag.setEnabled(request.enabled());
        flag.setRolloutPercentage(request.rolloutPercentage());
        flag.setEnvironment(request.environment().toUpperCase());
        flag.setCreatedBy(request.createdBy());
        flag.setUpdatedBy(request.createdBy());

        FeatureFlag saved = flagRepository.save(flag);
        auditService.record(saved.getFlagKey(), "CREATED", null,
                snapshot(saved), request.createdBy());
        publishAndCache(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<FeatureFlag> findAll(String environment) {
        return flagRepository.findAllByEnvironment(environment.toUpperCase());
    }

    @Transactional(readOnly = true)
    public FeatureFlag getRequired(String flagKey, String environment) {
        return flagRepository.findByFlagKeyAndEnvironment(
                flagKey, environment.toUpperCase())
                .orElseThrow(() -> new FlagNotFoundException(flagKey, environment));
    }

    @Transactional
    public FeatureFlag update(String flagKey, String environment, UpdateFlagRequest request) {
        FeatureFlag flag = getRequired(flagKey, environment);
        String oldValue = snapshot(flag);

        if (request.description() != null) flag.setDescription(request.description());
        if (request.enabled() != null) flag.setEnabled(request.enabled());
        if (request.rolloutPercentage() != null) {
            validatePercentage(request.rolloutPercentage());
            flag.setRolloutPercentage(request.rolloutPercentage());
        }
        if (request.updatedBy() != null) flag.setUpdatedBy(request.updatedBy());

        FeatureFlag saved = flagRepository.save(flag);
        auditService.record(flagKey, "UPDATED", oldValue,
                snapshot(saved), request.updatedBy());
        publishAndCache(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public EvaluationResponse evaluate(String flagKey, String userId, String environment) {
        FeatureFlag flag = getRequired(flagKey, environment);

        boolean enabled = flag.isEnabled()
                && rolloutService.isEligible(
                        flag.getFlagKey(), userId, flag.getRolloutPercentage());

        String reason = !flag.isEnabled() ? "FLAG_DISABLED"
                : enabled ? "ROLLOUT_MATCH" : "ROLLOUT_NOT_MATCH";

        return new EvaluationResponse(flagKey, enabled, reason,
                flag.getEnvironment(), flag.getVersion() == null ? 0 : flag.getVersion());
    }

    private void publishAndCache(FeatureFlag flag) {
        long version = flag.getVersion() == null ? 0 : flag.getVersion();
        FeatureFlagUpdatedEvent event = new FeatureFlagUpdatedEvent(
                flag.getFlagKey(), flag.getEnvironment(), flag.isEnabled(),
                flag.getRolloutPercentage(), version, Instant.now());

        String key = cacheKey(flag.getEnvironment(), flag.getFlagKey());
        String value = flag.isEnabled() + ":" + flag.getRolloutPercentage() + ":" + version;
        redisTemplate.opsForValue().set(key, value);
        eventPublisher.publish(event);
    }

    private String cacheKey(String environment, String flagKey) {
        return "feature:" + environment + ":" + flagKey;
    }

    private String snapshot(FeatureFlag flag) {
        return "{enabled:" + flag.isEnabled()
                + ",rolloutPercentage:" + flag.getRolloutPercentage()
                + ",environment:" + flag.getEnvironment() + "}";
    }

    private void validatePercentage(int percentage) {
        if (percentage < 0 || percentage > 100) {
            throw new IllegalArgumentException("rolloutPercentage must be between 0 and 100");
        }
    }

    public static class FlagNotFoundException extends RuntimeException {
        public FlagNotFoundException(String key, String environment) {
            super("Feature flag '" + key + "' not found in environment '" + environment + "'");
        }
    }
}
