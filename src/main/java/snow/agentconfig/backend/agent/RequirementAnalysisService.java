package snow.agentconfig.backend.agent;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.RequirementAnalysis;

@Service
public class RequirementAnalysisService {

    private final RequirementAnalyzer requirementAnalyzer;

    public RequirementAnalysisService(RequirementAnalyzer requirementAnalyzer) {
        this.requirementAnalyzer = requirementAnalyzer;
    }

    public RequirementAnalysis analyzeRequirement(String requirement) {
        if (requirement == null || requirement.trim().isEmpty()) {
            throw new IllegalArgumentException("Requirement cannot be null or empty");
        }
        RequirementAnalysis analysis = requirementAnalyzer.analyze(requirement);
        
        // Validation
        if (analysis == null) {
            throw new RuntimeException("Analysis returned null");
        }
        if (analysis.getDomain() == null || analysis.getDomain().trim().isEmpty()) {
            throw new RuntimeException("Invalid output: Domain cannot be null");
        }
        if (analysis.getGoal() == null || analysis.getGoal().trim().isEmpty()) {
            throw new RuntimeException("Invalid output: Goal cannot be empty");
        }
        if (analysis.getIntent() == null || analysis.getIntent().trim().isEmpty()) {
            throw new RuntimeException("Invalid output: Intent cannot be empty");
        }
        
        return analysis;
    }
}
