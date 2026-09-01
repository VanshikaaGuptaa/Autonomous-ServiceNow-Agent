package snow.agentconfig.backend.agent;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import snow.agentconfig.backend.agent.dto.DependencyAnalysisResult;
import snow.agentconfig.backend.agent.dto.InstanceAwareRequirement;
import snow.agentconfig.backend.agent.dto.RequirementAnalysis;
import snow.agentconfig.backend.agent.dto.RequirementAnalysisRequest;
import snow.agentconfig.backend.discovery.InstanceRequirementDiscoveryService;

import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class AssessmentController {

    private final RequirementAnalysisService analysisService;
    private final InstanceRequirementDiscoveryService instanceDiscoveryService;
    private final DependencyAnalysisService dependencyAnalysisService;

    public AssessmentController(
            RequirementAnalysisService analysisService,
            InstanceRequirementDiscoveryService instanceDiscoveryService,
            DependencyAnalysisService dependencyAnalysisService
    ) {
        this.analysisService = analysisService;
        this.instanceDiscoveryService = instanceDiscoveryService;
        this.dependencyAnalysisService = dependencyAnalysisService;
    }

    @PostMapping("/assess")
    public ResponseEntity<?> assessRequirement(@RequestBody RequirementAnalysisRequest request) {
        try {
            // 1. Analyze the requirement with Gemini
            RequirementAnalysis analysis = analysisService.analyzeRequirement(request.getRequirement());
            
            // 2. Discover instances from the ServiceNow environment (Entities)
            InstanceAwareRequirement awareRequirement = instanceDiscoveryService.discoverRequirement(analysis);

            // 3. Capability & Dependency Analysis (Blockers, dependencies, configuration)
            DependencyAnalysisResult assessment = dependencyAnalysisService.analyzeDependencies(awareRequirement);

            return ResponseEntity.ok(assessment);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to assess requirement: " + e.getMessage()));
        }
    }
}
