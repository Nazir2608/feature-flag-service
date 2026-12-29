package com.nazir.featureflag.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Query(value = """
            SELECT *
            FROM feature_flag_outbox
            WHERE (
                (status = 'PENDING'
                    AND next_attempt_at <= CURRENT_TIMESTAMP)
                OR
                (status = 'PROCESSING'
                    AND locked_until <= CURRENT_TIMESTAMP)
            )
            ORDER BY created_at ASC
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEvent> findPendingEventsForUpdate(@Param("batchSize") int batchSize);
}