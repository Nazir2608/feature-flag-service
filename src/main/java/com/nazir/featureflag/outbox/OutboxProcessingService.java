package com.nazir.featureflag.outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxProcessingService {

    private static final int BATCH_SIZE = 20;
    private static final long LEASE_MINUTES = 2;

    private final OutboxEventRepository repository;

    public OutboxProcessingService(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public List<OutboxEvent> claimPendingEvents() {
        List<OutboxEvent> events = repository.findPendingEventsForUpdate(BATCH_SIZE);
        Instant leaseExpiry = Instant.now().plusSeconds(LEASE_MINUTES * 60);

        for (OutboxEvent event : events) {
            event.markProcessing(leaseExpiry);
        }

        repository.saveAll(events);
        return events;
    }

    @Transactional
    public void markPublished(UUID eventId) {
        OutboxEvent event = repository.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Outbox event not found"));
        event.markPublished();
    }

    @Transactional
    public void markFailed(UUID eventId, String errorMessage) {
        OutboxEvent event = repository.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Outbox event not found"));
        event.markFailed(errorMessage);
    }
}