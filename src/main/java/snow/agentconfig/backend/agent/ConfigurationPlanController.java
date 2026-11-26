package snow.agentconfig.backend.agent;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import snow.agentconfig.backend.agent.dto.*;
import snow.agentconfig.backend.discovery.InstanceRequirementDiscoveryService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class ConfigurationPlanController {

    private final RequirementAnalysisService analysisService;
    private final InstanceRequirementDiscoveryService instanceDiscoveryService;
    private final DependencyAnalysisService dependencyAnalysisService;
    private final DocumentationResearchService researchService;
    private final ConfigurationPlannerService plannerService;
    private final PlanValidator planValidator;
    private final ConfigurationPlanRepository planRepository;

    public ConfigurationPlanController(
            RequirementAnalysisService analysisService,
            InstanceRequirementDiscoveryService instanceDiscoveryService,
            DependencyAnalysisService dependencyAnalysisService,
            DocumentationResearchService researchService,
            ConfigurationPlannerService plannerService,
            PlanValidator planValidator,
            ConfigurationPlanRepository planRepository
    ) {
        this.analysisService = analysisService;
        this.instanceDiscoveryService = instanceDiscoveryService;
        this.dependencyAnalysisService = dependencyAnalysisService;
        this.researchService = researchService;
        this.plannerService = plannerService;
        this.planValidator = planValidator;
        this.planRepository = planRepository;
    }

    @PostMapping("/plan")
    public ResponseEntity<?> planRequirement(@RequestBody RequirementAnalysisRequest request) {
        try {
            // 1. Analyze the requirement
            RequirementAnalysis analysis = analysisService.analyzeRequirement(request.getRequirement());
            
            // 2. Discover instances
            InstanceAwareRequirement awareRequirement = instanceDiscoveryService.discoverRequirement(analysis);

            // 3. Assess dependencies
            DependencyAnalysisResult assessment = dependencyAnalysisService.analyzeDependencies(awareRequirement);

            // 4. Research documentation
            List<DocumentationEvidence> evidence = researchService.research(analysis.getIntent(), analysis.getDomain());

            // 5. Generate plan
            ConfigurationPlan plan = plannerService.plan(assessment, evidence);

            // 6. Validate plan
            PlanValidation validation = planValidator.validate(plan, assessment);

            ConfigurationPlanResult result = new ConfigurationPlanResult();
            result.setRequirement(request.getRequirement());
            result.setAnalysis(analysis);
            result.setInstanceAssessment(assessment);
            result.setPlan(plan);
            result.setValidation(validation);
            
            // Separate ambiguities into optional vs required clarifications
            if (analysis.getAmbiguities() != null) {
                for (String amb : analysis.getAmbiguities()) {
                    if (amb.toLowerCase().contains("manager") || amb.toLowerCase().contains("members")) {
                        result.getOptionalInformation().add(amb);
                    } else {
                        result.getClarificationsRequired().add(amb);
                    }
                }
            }
            
            // Enforce access level clarification for GRANT_ACCESS if missing
            String intent = analysis.getIntent() != null ? analysis.getIntent().toUpperCase() : "";
            if ("GRANT_TABLE_ACCESS".equals(intent) || "GRANT_ACCESS".equals(intent)) {
                String capability = analysis.getDesiredOutcome() != null && analysis.getDesiredOutcome().getCapability() != null ? 
                                    analysis.getDesiredOutcome().getCapability().toLowerCase() : "";
                if (!capability.contains("read") && !capability.contains("write") && 
                    !capability.contains("create") && !capability.contains("delete")) {
                    
                    boolean alreadyAsked = result.getClarificationsRequired().stream()
                        .anyMatch(c -> c.toLowerCase().contains("access"));
                    if (!alreadyAsked) {
                        result.getClarificationsRequired().add("Specific access permissions (read, write, create, delete) were not specified.");
                    }
                }
            }
            
            if ("BLOCKED".equals(assessment.getStatus()) || "NEEDS_CLARIFICATION".equals(assessment.getStatus())) {
                result.setStatus(assessment.getStatus());
                result.setBlockers(assessment.getBlockers());
                result.setApprovalRequired(false);
                if (result.getPlan() != null) result.getPlan().setActions(new java.util.ArrayList<>());
            } else if (!result.getClarificationsRequired().isEmpty()) {
                result.setStatus("NEEDS_CLARIFICATION");
                result.setApprovalRequired(false);
                if (result.getPlan() != null) result.getPlan().setActions(new java.util.ArrayList<>());
            } else if (!validation.isValid()) {
                result.setStatus("INVALID_PLAN");
                result.setBlockers(validation.getErrors());
                result.setApprovalRequired(false);
                if (result.getPlan() != null) result.getPlan().setActions(new java.util.ArrayList<>());
            } else if (plan.getActions() == null || plan.getActions().isEmpty()) {
                result.setStatus("NO_CHANGES_REQUIRED");
                result.setApprovalRequired(false);
            } else {
                result.setStatus("READY_FOR_APPROVAL");
                result.setApprovalRequired(true);
                
                // Persist the plan
                String planId = java.util.UUID.randomUUID().toString();
                result.setPlanId(planId);
                
                ConfigurationPlanEntity entity = new ConfigurationPlanEntity();
                entity.setId(planId);
                entity.setRequirement(request.getRequirement());
                entity.setIntent(analysis.getIntent());
                entity.setStatus(PlanLifecycleStatus.PENDING_APPROVAL);
                entity.setApprovalRequired(true);
                entity.setActions(plan.getActions());
                entity.setValidations(plan.getValidations());
                entity.setCreatedAt(java.time.Instant.now());
                entity.setUpdatedAt(java.time.Instant.now());
                entity.setCreatedBy("system");
                
                planRepository.save(entity);
            }

            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to generate configuration plan: " + e.getMessage()));
        }
    }
}
