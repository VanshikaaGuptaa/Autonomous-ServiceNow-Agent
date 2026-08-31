package snow.agentconfig.backend.configuration.dto;

import java.util.List;

public class ResolvedField {
    private String field;
    private String label;
    private String type;
    private String definedOn;
    private boolean valid;
    private ResolvedReference reference;
    private List<String> errors;

    public ResolvedField() {}

    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getDefinedOn() { return definedOn; }
    public void setDefinedOn(String definedOn) { this.definedOn = definedOn; }
    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }
    public ResolvedReference getReference() { return reference; }
    public void setReference(ResolvedReference reference) { this.reference = reference; }
    public List<String> getErrors() { return errors; }
    public void setErrors(List<String> errors) { this.errors = errors; }
}
