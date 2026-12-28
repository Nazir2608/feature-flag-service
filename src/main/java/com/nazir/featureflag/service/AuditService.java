package com.nazir.featureflag.service;

import com.nazir.featureflag.entity.FeatureFlagAudit;
import com.nazir.featureflag.repository.FeatureFlagAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final FeatureFlagAuditRepository auditRepository;

    public AuditService(FeatureFlagAuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @Transactional
    public void record(String flagKey, String action, String oldValue,
                       String newValue, String changedBy) {
        FeatureFlagAudit audit = new FeatureFlagAudit();
        audit.setFlagKey(flagKey);
        audit.setAction(action);
        audit.setOldValue(oldValue);
        audit.setNewValue(newValue);
        audit.setChangedBy(changedBy == null || changedBy.isBlank()
                ? "system" : changedBy);
        auditRepository.save(audit);
    }
}
