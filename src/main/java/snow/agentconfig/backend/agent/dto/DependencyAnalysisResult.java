package snow.agentconfig.backend.agent.dto;

import java.util.List;

public class DependencyAnalysisResult {
    private String status; // READY, BLOCKED, AMBIGUOUS, INCOMPLETE, UNKNOWN
    private String domain;
    private List<Dependency> dependencies;
    private List<Dependency> existing;
    private List<String> blockers;
    private boolean canExecute;
    
    // Keeping a reference to the analysis so the frontend has everything
    private RequirementAnalysis analysis;

    public DependencyAnalysisResult() {}

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }

    public List<Dependency> getDependencies() { return dependencies; }
    public void setDependencies(List<Dependency> dependencies) { this.dependencies = dependencies; }

    public List<Dependency> getExisting() { return existing; }
    public void setExisting(List<Dependency> existing) { this.existing = existing; }

    public List<String> getBlockers() { return blockers; }
    public void setBlockers(List<String> blockers) { this.blockers = blockers; }

    public boolean isCanExecute() { return canExecute; }
    public void setCanExecute(boolean canExecute) { this.canExecute = canExecute; }

    public RequirementAnalysis getAnalysis() { return analysis; }
    public void setAnalysis(RequirementAnalysis analysis) { this.analysis = analysis; }
}
