package snow.agentconfig.backend.agent;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import snow.agentconfig.backend.agent.dto.InstanceAwareRequirement;
import snow.agentconfig.backend.agent.dto.RequirementAnalysis;
import snow.agentconfig.backend.agent.dto.RequirementAnalysisRequest;
import snow.agentconfig.backend.discovery.InstanceRequirementDiscoveryService;

import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class RequirementDiscoveryController {

    private final RequirementAnalysisService analysisService;
    private final InstanceRequirementDiscoveryService instanceDiscoveryService;

    public RequirementDiscoveryController(
            RequirementAnalysisService analysisService,
            InstanceRequirementDiscoveryService instanceDiscoveryService
    ) {
        this.analysisService = analysisService;
        this.instanceDiscoveryService = instanceDiscoveryService;
    }

    @PostMapping("/discover")
    public ResponseEntity<?> discoverRequirement(@RequestBody RequirementAnalysisRequest request) {
        try {
            // 1. Analyze the requirement with Gemini
            RequirementAnalysis analysis = analysisService.analyzeRequirement(request.getRequirement());
            
            // 2. Discover instances from the ServiceNow environment
            InstanceAwareRequirement awareRequirement = instanceDiscoveryService.discoverRequirement(analysis);

            return ResponseEntity.ok(awareRequirement);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to resolve requirement: " + e.getMessage()));
        }
    }
}
