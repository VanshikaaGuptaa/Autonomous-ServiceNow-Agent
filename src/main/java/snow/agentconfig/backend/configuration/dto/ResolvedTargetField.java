package snow.agentconfig.backend.configuration.dto;

public class ResolvedTargetField {
    private String name;
    private String label;
    private boolean valid;

    public ResolvedTargetField() {}

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }
}
