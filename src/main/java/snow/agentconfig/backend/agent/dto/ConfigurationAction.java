package snow.agentconfig.backend.agent.dto;

import java.util.List;
import java.util.Map;

public class ConfigurationAction {
    private int step;
    private String type; // CREATE_RECORD, UPDATE_RECORD, CREATE_RELATIONSHIP, ASSIGN_ROLE, CONFIGURE_MEMBERSHIP, etc.
    private String description;
    private String target;
    private String table;
    private String recordIdentifier;
    private Map<String, Object> fields;
    private String reason;
    private List<Integer> dependencies; // step IDs this action depends on
    private List<DocumentationEvidence> evidence;
    private String risk; // LOW, MEDIUM, HIGH, CRITICAL
    private boolean requiresApproval;

    public ConfigurationAction() {}

    public int getStep() { return step; }
    public void setStep(int step) { this.step = step; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }

    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }

    public String getRecordIdentifier() { return recordIdentifier; }
    public void setRecordIdentifier(String recordIdentifier) { this.recordIdentifier = recordIdentifier; }

    public Map<String, Object> getFields() { return fields; }
    public void setFields(Map<String, Object> fields) { this.fields = fields; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public List<Integer> getDependencies() { return dependencies; }
    public void setDependencies(List<Integer> dependencies) { this.dependencies = dependencies; }

    public List<DocumentationEvidence> getEvidence() { return evidence; }
    public void setEvidence(List<DocumentationEvidence> evidence) { this.evidence = evidence; }

    public String getRisk() { return risk; }
    public void setRisk(String risk) { this.risk = risk; }

    public boolean isRequiresApproval() { return requiresApproval; }
    public void setRequiresApproval(boolean requiresApproval) { this.requiresApproval = requiresApproval; }
}
