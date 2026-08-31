package snow.agentconfig.backend.configuration.dto;

import java.util.List;

public class ConfigurationPreviewResponse {
    private boolean valid;
    private ResolvedTable table;
    private List<ResolvedField> fields;
    private List<String> errors;

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public ResolvedTable getTable() {
        return table;
    }

    public void setTable(ResolvedTable table) {
        this.table = table;
    }

    public List<ResolvedField> getFields() {
        return fields;
    }

    public void setFields(List<ResolvedField> fields) {
        this.fields = fields;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }
}
