package snow.agentconfig.backend.agent.dto;

import java.time.Instant;
import java.util.List;

public class ConfigurationPlanEntity {
    private String id;
    private String requirement;
    private String intent;
    private PlanLifecycleStatus status;
    private boolean approvalRequired;
    private List<ConfigurationAction> actions;
    private List<String> validations;
    
    private Instant createdAt;
    private Instant updatedAt;
    private String createdBy;
    private Instant approvedAt;
    private String approvedBy;
    private Instant executedAt;
    private String executedBy;
    
    private String executionResult;
    private String failureReason;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getRequirement() { return requirement; }
    public void setRequirement(String requirement) { this.requirement = requirement; }

    public String getIntent() { return intent; }
    public void setIntent(String intent) { this.intent = intent; }

    public PlanLifecycleStatus getStatus() { return status; }
    public void setStatus(PlanLifecycleStatus status) { this.status = status; }

    public boolean isApprovalRequired() { return approvalRequired; }
    public void setApprovalRequired(boolean approvalRequired) { this.approvalRequired = approvalRequired; }

    public List<ConfigurationAction> getActions() { return actions; }
    public void setActions(List<ConfigurationAction> actions) { this.actions = actions; }

    public List<String> getValidations() { return validations; }
    public void setValidations(List<String> validations) { this.validations = validations; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public Instant getExecutedAt() { return executedAt; }
    public void setExecutedAt(Instant executedAt) { this.executedAt = executedAt; }

    public String getExecutedBy() { return executedBy; }
    public void setExecutedBy(String executedBy) { this.executedBy = executedBy; }

    public String getExecutionResult() { return executionResult; }
    public void setExecutionResult(String executionResult) { this.executionResult = executionResult; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
