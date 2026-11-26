package snow.agentconfig.backend.agent.dto;

import java.util.ArrayList;
import java.util.List;

public class ConfigurationPlanResult {
    private String planId;
    private String status; // READY_FOR_APPROVAL, BLOCKED, NEEDS_CLARIFICATION, NO_CHANGES_REQUIRED, INCOMPLETE
    private String requirement;
    private RequirementAnalysis analysis;
    private DependencyAnalysisResult instanceAssessment;
    private ConfigurationPlan plan;
    private PlanValidation validation;
    private boolean approvalRequired;
    private List<String> blockers;
    private List<String> clarificationsRequired;
    private List<String> optionalInformation;

    public ConfigurationPlanResult() {
        this.clarificationsRequired = new ArrayList<>();
        this.optionalInformation = new ArrayList<>();
    }

    public String getPlanId() { return planId; }
    public void setPlanId(String planId) { this.planId = planId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRequirement() { return requirement; }
    public void setRequirement(String requirement) { this.requirement = requirement; }

    public RequirementAnalysis getAnalysis() { return analysis; }
    public void setAnalysis(RequirementAnalysis analysis) { this.analysis = analysis; }

    public DependencyAnalysisResult getInstanceAssessment() { return instanceAssessment; }
    public void setInstanceAssessment(DependencyAnalysisResult instanceAssessment) { this.instanceAssessment = instanceAssessment; }

    public ConfigurationPlan getPlan() { return plan; }
    public void setPlan(ConfigurationPlan plan) { this.plan = plan; }

    public PlanValidation getValidation() { return validation; }
    public void setValidation(PlanValidation validation) { this.validation = validation; }

    public boolean isApprovalRequired() { return approvalRequired; }
    public void setApprovalRequired(boolean approvalRequired) { this.approvalRequired = approvalRequired; }

    public List<String> getBlockers() { return blockers; }
    public void setBlockers(List<String> blockers) { this.blockers = blockers; }

    public List<String> getClarificationsRequired() { return clarificationsRequired; }
    public void setClarificationsRequired(List<String> clarificationsRequired) { this.clarificationsRequired = clarificationsRequired; }

    public List<String> getOptionalInformation() { return optionalInformation; }
    public void setOptionalInformation(List<String> optionalInformation) { this.optionalInformation = optionalInformation; }
}
