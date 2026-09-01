package snow.agentconfig.backend.agent;

import snow.agentconfig.backend.agent.dto.RequirementAnalysis;

public interface RequirementAnalyzer {
    RequirementAnalysis analyze(String requirement);
}
