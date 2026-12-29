package com.nazir.featureflag.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nazir.featureflag.event.FeatureFlagUpdatedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxService {

    private static final String EVENT_TYPE = "FEATURE_FLAG_UPDATED";

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void saveFeatureFlagEvent(FeatureFlagUpdatedEvent event) {

        try {
            String payload = objectMapper.writeValueAsString(event);

            String aggregateKey = event.environment() + ":" + event.flagKey();

            OutboxEvent outboxEvent = OutboxEvent.create(aggregateKey, EVENT_TYPE, payload);

            outboxEventRepository.save(outboxEvent);

        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize feature flag event", exception);
        }
    }
}