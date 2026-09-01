package snow.agentconfig.backend.agent.dto;

import java.util.Map;

public class MatchRecord {
    private String sysId;
    private String name;
    private Map<String, Object> fields;

    public MatchRecord() {}

    public MatchRecord(String sysId, String name, Map<String, Object> fields) {
        this.sysId = sysId;
        this.name = name;
        this.fields = fields;
    }

    public String getSysId() {
        return sysId;
    }

    public void setSysId(String sysId) {
        this.sysId = sysId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Map<String, Object> getFields() {
        return fields;
    }

    public void setFields(Map<String, Object> fields) {
        this.fields = fields;
    }
}
