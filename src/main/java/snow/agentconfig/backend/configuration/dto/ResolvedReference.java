package snow.agentconfig.backend.configuration.dto;

public class ResolvedReference {
    private String table;
    private String label;
    private ResolvedTargetField targetField;

    public ResolvedReference() {}

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public ResolvedTargetField getTargetField() {
        return targetField;
    }

    public void setTargetField(ResolvedTargetField targetField) {
        this.targetField = targetField;
    }
}
