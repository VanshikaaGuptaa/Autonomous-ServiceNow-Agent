package snow.agentconfig.backend.agent;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import snow.agentconfig.backend.agent.dto.RequirementAnalysis;
import snow.agentconfig.backend.agent.dto.RequirementAnalysisRequest;

import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class RequirementAnalysisController {

    private final RequirementAnalysisService analysisService;

    public RequirementAnalysisController(RequirementAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<?> analyze(@RequestBody RequirementAnalysisRequest request) {
        try {
            RequirementAnalysis analysis = analysisService.analyzeRequirement(request.getRequirement());
            return ResponseEntity.ok(analysis);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            // Do not expose raw provider errors
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to analyze requirement: Internal error"));
        }
    }
}
