package snow.agentconfig.backend.agent;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import snow.agentconfig.backend.agent.dto.ConfigurationPlanEntity;
import snow.agentconfig.backend.agent.dto.PlanLifecycleStatus;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/agent/plans")
public class PlanExecutionController {

    private final ConfigurationPlanRepository planRepository;
    private final ConfigurationExecutionService executionService;

    public PlanExecutionController(ConfigurationPlanRepository planRepository, ConfigurationExecutionService executionService) {
        this.planRepository = planRepository;
        this.executionService = executionService;
    }

    @PostMapping("/{planId}/approve")
    public ResponseEntity<?> approvePlan(@PathVariable String planId) {
        Optional<ConfigurationPlanEntity> planOpt = planRepository.findById(planId);
        if (planOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Plan not found"));
        }

        ConfigurationPlanEntity plan = planOpt.get();

        if (plan.getStatus() != PlanLifecycleStatus.PENDING_APPROVAL) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Plan is not in PENDING_APPROVAL state"));
        }

        // Validate plan is not expired (mock: plans older than 1 hour are expired)
        if (plan.getCreatedAt().isBefore(Instant.now().minusSeconds(3600))) {
            plan.setStatus(PlanLifecycleStatus.EXPIRED);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Plan has expired. Please regenerate."));
        }

        plan.setStatus(PlanLifecycleStatus.APPROVED);
        plan.setApprovedAt(Instant.now());
        plan.setApprovedBy("user"); // mock authenticated user
        plan.setUpdatedAt(Instant.now());
        
        planRepository.save(plan);

        return ResponseEntity.ok(plan);
    }

    @PostMapping("/{planId}/reject")
    public ResponseEntity<?> rejectPlan(@PathVariable String planId, @RequestBody(required = false) Map<String, String> body) {
        Optional<ConfigurationPlanEntity> planOpt = planRepository.findById(planId);
        if (planOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Plan not found"));
        }

        ConfigurationPlanEntity plan = planOpt.get();

        if (plan.getStatus() != PlanLifecycleStatus.PENDING_APPROVAL) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Plan is not in PENDING_APPROVAL state"));
        }

        plan.setStatus(PlanLifecycleStatus.REJECTED);
        plan.setUpdatedAt(Instant.now());
        
        String reason = (body != null && body.containsKey("reason")) ? body.get("reason") : "No reason provided";
        plan.setFailureReason("Rejected by user: " + reason);

        planRepository.save(plan);

        return ResponseEntity.ok(plan);
    }

    @PostMapping("/{planId}/execute")
    public ResponseEntity<?> executePlan(@PathVariable String planId) {
        Optional<ConfigurationPlanEntity> planOpt = planRepository.findById(planId);
        if (planOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Plan not found"));
        }

        ConfigurationPlanEntity plan = planOpt.get();

        // Idempotency check: if already completed/failed, return it
        if (plan.getStatus() == PlanLifecycleStatus.COMPLETED || plan.getStatus() == PlanLifecycleStatus.FAILED || plan.getStatus() == PlanLifecycleStatus.PARTIALLY_COMPLETED) {
            return ResponseEntity.ok(plan);
        }

        if (plan.getStatus() != PlanLifecycleStatus.APPROVED) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Plan must be in APPROVED state to execute", "status", plan.getStatus()));
        }
        
        // Prevent double execution
        synchronized (plan) {
            if (plan.getStatus() == PlanLifecycleStatus.EXECUTING) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Plan is already executing"));
            }
            plan.setStatus(PlanLifecycleStatus.EXECUTING);
            plan.setExecutedAt(Instant.now());
            plan.setExecutedBy("system");
            planRepository.save(plan);
        }

        try {
            // Revalidation and Execution
            ConfigurationPlanEntity executedPlan = executionService.executePlan(plan);
            return ResponseEntity.ok(executedPlan);
        } catch (Exception e) {
            plan.setStatus(PlanLifecycleStatus.FAILED);
            plan.setFailureReason(e.getMessage());
            planRepository.save(plan);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(plan);
        }
    }
}
