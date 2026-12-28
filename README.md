# Feature Flag Service

A Java 21 / Spring Boot starter for managing feature flags and gradual rollouts for an e-commerce Diwali sale.

## Included

- Feature flag CRUD starter APIs
- PostgreSQL persistence with JPA
- Deterministic SHA-256 percentage bucketing
- Basic targeting-rule model and evaluator
- Redis configuration cache write-through starter
- Kafka configuration-change event publisher
- Audit record persistence
- Development-only Spring Security configuration
- Docker Compose for PostgreSQL, Redis and Kafka

## Requirements

- Java 21+
- Maven 3.9+
- Docker Desktop

## Run infrastructure

```bash
docker compose up -d
```

## Run the application

```bash
./mvnw spring-boot:run
```

If Maven Wrapper has not yet been generated, use:

```bash
mvn spring-boot:run
```

Application: `http://localhost:8080`

## Example API calls

Create a Diwali homepage flag:

```bash
curl -X POST http://localhost:8080/api/admin/flags \
  -H 'Content-Type: application/json' \
  -d '{
    "flagKey": "DIWALI_HOME_PAGE",
    "description": "New Diwali sale homepage",
    "enabled": true,
    "rolloutPercentage": 25,
    "environment": "PROD",
    "createdBy": "admin"
  }'
```

Evaluate a customer:

```bash
curl -X POST 'http://localhost:8080/api/flags/evaluate?flagKey=DIWALI_HOME_PAGE&userId=USER_1001&environment=PROD'
```

Update rollout to 50%:

```bash
curl -X PUT 'http://localhost:8080/api/admin/flags/DIWALI_HOME_PAGE?environment=PROD' \
  -H 'Content-Type: application/json' \
  -d '{
    "rolloutPercentage": 50,
    "updatedBy": "admin"
  }'
```

## Package structure

```text
com.nazir.featureflag
├── config
│   ├── KafkaConfig.java
│   ├── RedisConfig.java
│   └── SecurityConfig.java
├── controller
│   └── FeatureFlagController.java
├── dto
│   ├── CreateFlagRequest.java
│   ├── EvaluationResponse.java
│   └── UpdateFlagRequest.java
├── entity
│   ├── FeatureFlag.java
│   ├── FeatureFlagAudit.java
│   └── FeatureFlagRule.java
├── event
│   └── FeatureFlagUpdatedEvent.java
├── repository
│   ├── FeatureFlagAuditRepository.java
│   ├── FeatureFlagRepository.java
│   └── FeatureFlagRuleRepository.java
├── service
│   ├── AuditService.java
│   ├── FeatureFlagService.java
│   ├── RolloutService.java
│   └── TargetingService.java
└── FeatureFlagApplication.java
```

## Important next steps

This is a starting scaffold, not a production-ready service. Build in this order:

1. Add centralized exception handling and a standard API response DTO.
2. Add Flyway migrations; replace `ddl-auto: update` with `validate`.
3. Add integration tests for CRUD and rollout bucketing.
4. Connect targeting rules to the evaluation flow.
5. Add a Kafka consumer and local SDK/config refresh strategy.
6. Add transactional outbox so DB changes and event publication stay reliable.
7. Add authentication, admin RBAC, authorization and audit actor extraction.
8. Add cache fallback, TTL/version handling and concurrency tests.

The current security configuration permits requests for local development only. Do not deploy it as-is.
