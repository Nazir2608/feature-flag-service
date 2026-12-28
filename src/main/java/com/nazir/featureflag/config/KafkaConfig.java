package com.nazir.featureflag.config;

import com.nazir.featureflag.event.FeatureFlagUpdatedEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
public class KafkaConfig {

    public static final String FEATURE_FLAG_UPDATED_TOPIC = "feature-flag-updated";

    @Bean
    public NewTopic featureFlagUpdatedTopic() {
        return TopicBuilder.name(FEATURE_FLAG_UPDATED_TOPIC)
                .partitions(3)
                .replicas(1) // Increase for a multi-broker production cluster.
                .build();
    }

    @Bean
    public FeatureFlagEventPublisher featureFlagEventPublisher(KafkaTemplate<Object, Object> kafkaTemplate) {
        return event -> kafkaTemplate.send(FEATURE_FLAG_UPDATED_TOPIC, event.flagKey(), event);
    }

    @FunctionalInterface
    public interface FeatureFlagEventPublisher {
        void publish(FeatureFlagUpdatedEvent event);
    }
}
