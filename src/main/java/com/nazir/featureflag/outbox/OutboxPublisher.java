
package com.nazir.featureflag.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nazir.featureflag.config.KafkaConfig;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxProcessingService processingService;
    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public OutboxPublisher(OutboxProcessingService processingService, KafkaTemplate<Object, Object> kafkaTemplate, ObjectMapper objectMapper) {
        this.processingService = processingService;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        log.info("Outbox publisher polling for pending events...");

        var events = processingService.claimPendingEvents();

        log.info("Outbox publisher claimed {} events", events.size());

        for (OutboxEvent event : events) {
            publishEvent(event);
        }
    }

    private void publishEvent(OutboxEvent event) {

        try {
            Object payload = objectMapper.readTree(event.getPayload());
            var result = kafkaTemplate.send(KafkaConfig.FEATURE_FLAG_UPDATED_TOPIC, event.getAggregateKey(), payload).get(10, TimeUnit.SECONDS);
            RecordMetadata metadata = result.getRecordMetadata();
            processingService.markPublished(event.getId());
            log.info("Outbox event published successfully. id={}, key={}, partition={}, offset={}", event.getId(), event.getAggregateKey(), metadata.partition(), metadata.offset());

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.error("Kafka publishing interrupted for event {}", event.getId(), exception);
            processingService.markFailed(event.getId(), "Kafka publishing interrupted");

        } catch (ExecutionException | TimeoutException exception) {
            log.error("Kafka publishing failed for event {}", event.getId(), exception);
            processingService.markFailed(event.getId(), exception.getMessage());

        } catch (Exception exception) {
            log.error("Unexpected error publishing event {}", event.getId(), exception);
            processingService.markFailed(event.getId(), exception.getMessage());
        }
    }
}
