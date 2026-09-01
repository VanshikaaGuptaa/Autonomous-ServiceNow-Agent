package snow.agentconfig.backend.agent.dto;

import java.util.Map;

public class InstanceAwareRequirement {
    private RequirementAnalysis analysis;
    private Map<String, ResolvedEntity> resolvedEntities;

    public InstanceAwareRequirement() {}

    public InstanceAwareRequirement(RequirementAnalysis analysis, Map<String, ResolvedEntity> resolvedEntities) {
        this.analysis = analysis;
        this.resolvedEntities = resolvedEntities;
    }

    public RequirementAnalysis getAnalysis() {
        return analysis;
    }

    public void setAnalysis(RequirementAnalysis analysis) {
        this.analysis = analysis;
    }

    public Map<String, ResolvedEntity> getResolvedEntities() {
        return resolvedEntities;
    }

    public void setResolvedEntities(Map<String, ResolvedEntity> resolvedEntities) {
        this.resolvedEntities = resolvedEntities;
    }
}
