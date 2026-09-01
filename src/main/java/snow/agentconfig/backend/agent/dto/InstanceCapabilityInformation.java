package snow.agentconfig.backend.agent.dto;

import java.util.List;

public class InstanceCapabilityInformation {
    private String capability;
    private boolean available;
    private List<CapabilityEvidence> evidence;

    public InstanceCapabilityInformation() {}

    public InstanceCapabilityInformation(String capability, boolean available, List<CapabilityEvidence> evidence) {
        this.capability = capability;
        this.available = available;
        this.evidence = evidence;
    }

    public String getCapability() { return capability; }
    public void setCapability(String capability) { this.capability = capability; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public List<CapabilityEvidence> getEvidence() { return evidence; }
    public void setEvidence(List<CapabilityEvidence> evidence) { this.evidence = evidence; }
}
