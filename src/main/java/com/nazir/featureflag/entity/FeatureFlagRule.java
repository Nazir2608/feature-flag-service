package com.nazir.featureflag.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "feature_flag_rules")
public class FeatureFlagRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flag_id", nullable = false)
    private FeatureFlag featureFlag;

    @Column(nullable = false, length = 100)
    private String attribute; // e.g. customerTier, region, userId

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RuleOperator operator;

    @Column(name = "attribute_value", nullable = false, length = 500)
    private String attributeValue;

    public enum RuleOperator {
        EQUALS, NOT_EQUALS, IN, NOT_IN
    }

    public Long getId() { return id; }
    public FeatureFlag getFeatureFlag() { return featureFlag; }
    public void setFeatureFlag(FeatureFlag featureFlag) { this.featureFlag = featureFlag; }
    public String getAttribute() { return attribute; }
    public void setAttribute(String attribute) { this.attribute = attribute; }
    public RuleOperator getOperator() { return operator; }
    public void setOperator(RuleOperator operator) { this.operator = operator; }
    public String getAttributeValue() { return attributeValue; }
    public void setAttributeValue(String attributeValue) { this.attributeValue = attributeValue; }
}
