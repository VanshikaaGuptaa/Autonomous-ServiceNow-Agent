package snow.agentconfig.backend.agent.dto;

import java.util.List;

public class ConfigurationPlan {
    private String summary;
    private List<ConfigurationAction> actions;
    private List<String> validations; // like validation steps to perform later

    public ConfigurationPlan() {}

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public List<ConfigurationAction> getActions() { return actions; }
    public void setActions(List<ConfigurationAction> actions) { this.actions = actions; }

    public List<String> getValidations() { return validations; }
    public void setValidations(List<String> validations) { this.validations = validations; }
}
