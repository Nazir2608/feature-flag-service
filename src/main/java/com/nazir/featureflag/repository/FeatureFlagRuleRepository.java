package com.nazir.featureflag.repository;

import com.nazir.featureflag.entity.FeatureFlagRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeatureFlagRuleRepository extends JpaRepository<FeatureFlagRule, Long> {
    List<FeatureFlagRule> findAllByFeatureFlagId(Long featureFlagId);
    void deleteAllByFeatureFlagId(Long featureFlagId);
}
