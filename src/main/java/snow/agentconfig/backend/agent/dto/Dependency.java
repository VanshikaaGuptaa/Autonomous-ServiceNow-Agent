package snow.agentconfig.backend.agent.dto;

public class Dependency {
    private String type; // CAPABILITY, PLUGIN, APPLICATION, TABLE, FIELD, ENTITY, RELATIONSHIP, ROLE, CONFIGURATION
    private String name;
    private String status; // AVAILABLE, MISSING, AMBIGUOUS, UNKNOWN, NOT_REQUIRED
    private String reason;

    public Dependency() {}

    public Dependency(String type, String name, String status, String reason) {
        this.type = type;
        this.name = name;
        this.status = status;
        this.reason = reason;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
