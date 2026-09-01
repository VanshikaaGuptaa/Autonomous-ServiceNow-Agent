package snow.agentconfig.backend.agent.dto;

public class DesiredOutcomeDto {
    private String capability;
    private String target;
    private String actor;
    private String actingOnBehalfOf;

    public String getCapability() {
        return capability;
    }

    public void setCapability(String capability) {
        this.capability = capability;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getActor() {
        return actor;
    }

    public void setActor(String actor) {
        this.actor = actor;
    }

    public String getActingOnBehalfOf() {
        return actingOnBehalfOf;
    }

    public void setActingOnBehalfOf(String actingOnBehalfOf) {
        this.actingOnBehalfOf = actingOnBehalfOf;
    }
}
