
package com.nazir.featureflag.outbox;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "feature_flag_outbox",
        indexes = {
                @Index(
                        name = "idx_outbox_pending",
                        columnList = "status, next_attempt_at, created_at"
                )
        }
)
public class OutboxEvent {

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String aggregateKey;

    @Column(nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant nextAttemptAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant publishedAt;

    @Column(columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    protected OutboxEvent() {
    }

    public static OutboxEvent create(
            String aggregateKey,
            String eventType,
            String payload
    ) {
        OutboxEvent event = new OutboxEvent();

        event.id = UUID.randomUUID();
        event.aggregateKey = aggregateKey;
        event.eventType = eventType;
        event.payload = payload;
        event.status = OutboxStatus.PENDING;
        event.attempts = 0;
        event.createdAt = Instant.now();
        event.nextAttemptAt = Instant.now();

        return event;
    }

    public void markProcessing(Instant leaseExpiry) {
        this.status = OutboxStatus.PROCESSING;
        this.lockedUntil = leaseExpiry;
    }

    public void markPublished() {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.lastError = null;
        this.lockedUntil = null;
    }

    public void markFailed(String errorMessage) {
        this.attempts++;

        long delaySeconds = Math.min(
                300,
                (long) Math.pow(2, Math.min(attempts, 8))
        );

        this.nextAttemptAt = Instant.now().plusSeconds(delaySeconds);
        this.status = OutboxStatus.PENDING;
        this.lastError = errorMessage;
        this.lockedUntil = null;
    }

    public UUID getId() {
        return id;
    }

    public String getAggregateKey() {
        return aggregateKey;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }
}
