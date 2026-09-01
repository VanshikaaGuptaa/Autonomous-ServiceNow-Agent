package snow.agentconfig.backend.agent.dto;

import java.util.List;

public class PlanValidation {
    private boolean valid;
    private List<String> errors;

    public PlanValidation() {}

    public PlanValidation(boolean valid, List<String> errors) {
        this.valid = valid;
        this.errors = errors;
    }

    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }

    public List<String> getErrors() { return errors; }
    public void setErrors(List<String> errors) { this.errors = errors; }
}
