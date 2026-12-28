package com.nazir.featureflag.repository;

import com.nazir.featureflag.entity.FeatureFlagAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeatureFlagAuditRepository extends JpaRepository<FeatureFlagAudit, Long> {
    List<FeatureFlagAudit> findAllByFlagKeyOrderByCreatedAtDesc(String flagKey);
}
