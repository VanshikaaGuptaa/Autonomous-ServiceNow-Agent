package snow.agentconfig.backend.configuration.dto;

import java.util.List;

public class ConfigurationPreviewRequest {
    private String table;
    private List<FieldRequest> fields;

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public List<FieldRequest> getFields() {
        return fields;
    }

    public void setFields(List<FieldRequest> fields) {
        this.fields = fields;
    }

    public static class FieldRequest {
        private String field;
        private ReferenceRequest reference;

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public ReferenceRequest getReference() {
            return reference;
        }

        public void setReference(ReferenceRequest reference) {
            this.reference = reference;
        }
    }

    public static class ReferenceRequest {
        private String targetField;

        public String getTargetField() {
            return targetField;
        }

        public void setTargetField(String targetField) {
            this.targetField = targetField;
        }
    }
}
