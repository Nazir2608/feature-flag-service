package com.nazir.featureflag.event;

import java.time.Instant;

public record FeatureFlagUpdatedEvent(
        String flagKey,
        String environment,
        boolean enabled,
        int rolloutPercentage,
        long version,
        Instant occurredAt
) {}
