package com.policyforge.pap.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;

/**
 * Represents an authorization policy with versioning support.
 */
@Entity
@Table(name = "policies")
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private String targetResource;

    @Column(nullable = false)
    private String targetAction;

    @ElementCollection
    @CollectionTable(name = "policy_conditions", joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "condition_expression")
    private List<String> conditions;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Effect effect;

    @Column(nullable = false)
    private Integer version;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "logical_operator")
    @Enumerated(EnumType.STRING)
    private LogicalOperator operator = LogicalOperator.AND;

    public enum Effect {
        ALLOW, DENY
    }

    public enum LogicalOperator {
        AND, OR, NOT
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.version == null) {
            this.version = 1;
        }
        this.active = true;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTargetResource() { return targetResource; }
    public void setTargetResource(String targetResource) { this.targetResource = targetResource; }

    public String getTargetAction() { return targetAction; }
    public void setTargetAction(String targetAction) { this.targetAction = targetAction; }

    public List<String> getConditions() { return conditions; }
    public void setConditions(List<String> conditions) { this.conditions = conditions; }

    public Effect getEffect() { return effect; }
    public void setEffect(Effect effect) { this.effect = effect; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LogicalOperator getOperator() { return operator; }
    public void setOperator(LogicalOperator operator) { this.operator = operator; }
}
