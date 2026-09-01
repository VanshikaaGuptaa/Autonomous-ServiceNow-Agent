package snow.agentconfig.backend.discovery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.CapabilityEvidence;
import snow.agentconfig.backend.agent.dto.InstanceCapabilityInformation;

import java.util.ArrayList;
import java.util.List;

@Service
public class CapabilityDiscoveryService {

    private final TableDiscoveryService tableDiscoveryService;
    private final ObjectMapper objectMapper;

    public CapabilityDiscoveryService(TableDiscoveryService tableDiscoveryService, ObjectMapper objectMapper) {
        this.tableDiscoveryService = tableDiscoveryService;
        this.objectMapper = objectMapper;
    }

    public InstanceCapabilityInformation isCapabilityAvailable(String capability) {
        if (capability == null || capability.isBlank()) {
            return new InstanceCapabilityInformation("UNKNOWN", false, List.of(
                    new CapabilityEvidence("CAPABILITY", "UNKNOWN", "UNKNOWN", "No capability specified to discover.")
            ));
        }

        List<CapabilityEvidence> evidence = new ArrayList<>();
        boolean available = false;

        try {
            switch (capability.toUpperCase()) {
                case "CSM":
                    // Check for CSM case table
                    String csmTableResult = tableDiscoveryService.getTable("sn_customerservice_case");
                    boolean csmTableExists = hasResults(csmTableResult);
                    if (csmTableExists) {
                        evidence.add(new CapabilityEvidence("TABLE", "sn_customerservice_case", "FOUND", "Expected CSM case table was found."));
                        available = true;
                    } else {
                        evidence.add(new CapabilityEvidence("TABLE", "sn_customerservice_case", "NOT_FOUND", "Expected CSM case table was not found."));
                        available = false;
                    }
                    // Could add more plugin checks here in the future
                    break;
                case "ITSM":
                    // Check for incident table
                    String itsmTableResult = tableDiscoveryService.getTable("incident");
                    boolean itsmTableExists = hasResults(itsmTableResult);
                    if (itsmTableExists) {
                        evidence.add(new CapabilityEvidence("TABLE", "incident", "FOUND", "Expected ITSM incident table was found."));
                        available = true;
                    } else {
                        evidence.add(new CapabilityEvidence("TABLE", "incident", "NOT_FOUND", "Expected ITSM incident table was not found."));
                        available = false;
                    }
                    break;
                default:
                    evidence.add(new CapabilityEvidence("CAPABILITY", capability, "UNKNOWN", "Discovery mechanism for this capability is not yet implemented."));
                    available = true; // Default to true so we don't unnecessarily block unknown domains during MVP
                    break;
            }
        } catch (Exception e) {
            evidence.add(new CapabilityEvidence("ERROR", capability, "UNKNOWN", "Capability discovery failed due to exception: " + e.getMessage()));
            available = false;
        }

        return new InstanceCapabilityInformation(capability, available, evidence);
    }

    private boolean hasResults(String jsonResponse) {
        try {
            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode resultNode = root.path("result");
            return resultNode.isArray() && resultNode.size() > 0;
        } catch (Exception e) {
            return false;
        }
    }
}
