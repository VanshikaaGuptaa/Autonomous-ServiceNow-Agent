package snow.agentconfig.backend.agent.dto;

import java.util.List;

public class CapabilityEvidence {
    private String type; // PLUGIN, TABLE, APPLICATION, etc.
    private String name;
    private String status; // NOT_FOUND, INSTALLED, etc.
    private String message;

    public CapabilityEvidence() {}

    public CapabilityEvidence(String type, String name, String status, String message) {
        this.type = type;
        this.name = name;
        this.status = status;
        this.message = message;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
