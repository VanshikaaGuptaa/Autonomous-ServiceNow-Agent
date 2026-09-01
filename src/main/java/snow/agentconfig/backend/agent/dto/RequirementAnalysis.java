package snow.agentconfig.backend.agent.dto;

import java.util.List;
import java.util.Map;

public class RequirementAnalysis {
    private String domain;
    private String intent;
    private String goal;
    private Map<String, EntityDto> entities;
    private DesiredOutcomeDto desiredOutcome;
    private List<String> ambiguities;

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public String getGoal() {
        return goal;
    }

    public void setGoal(String goal) {
        this.goal = goal;
    }

    public Map<String, EntityDto> getEntities() {
        return entities;
    }

    public void setEntities(Map<String, EntityDto> entities) {
        this.entities = entities;
    }

    public DesiredOutcomeDto getDesiredOutcome() {
        return desiredOutcome;
    }

    public void setDesiredOutcome(DesiredOutcomeDto desiredOutcome) {
        this.desiredOutcome = desiredOutcome;
    }

    public List<String> getAmbiguities() {
        return ambiguities;
    }

    public void setAmbiguities(List<String> ambiguities) {
        this.ambiguities = ambiguities;
    }
}
