package com.nazir.featureflag.repository;

import com.nazir.featureflag.entity.FeatureFlag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeatureFlagRepository extends JpaRepository<FeatureFlag, Long> {
    Optional<FeatureFlag> findByFlagKeyAndEnvironment(String flagKey, String environment);
    List<FeatureFlag> findAllByEnvironment(String environment);
    boolean existsByFlagKeyAndEnvironment(String flagKey, String environment);
}
