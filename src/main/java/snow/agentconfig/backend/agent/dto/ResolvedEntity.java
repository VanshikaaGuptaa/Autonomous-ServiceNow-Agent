package snow.agentconfig.backend.agent.dto;

import java.util.List;

public class ResolvedEntity {
    private String query;
    private ResolutionStatus status;
    private List<MatchRecord> matches;

    public ResolvedEntity() {}

    public ResolvedEntity(String query, ResolutionStatus status, List<MatchRecord> matches) {
        this.query = query;
        this.status = status;
        this.matches = matches;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public ResolutionStatus getStatus() {
        return status;
    }

    public void setStatus(ResolutionStatus status) {
        this.status = status;
    }

    public List<MatchRecord> getMatches() {
        return matches;
    }

    public void setMatches(List<MatchRecord> matches) {
        this.matches = matches;
    }
}
