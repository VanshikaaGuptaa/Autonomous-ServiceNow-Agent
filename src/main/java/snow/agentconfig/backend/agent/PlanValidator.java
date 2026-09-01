package snow.agentconfig.backend.agent;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class PlanValidator {

    public PlanValidation validate(ConfigurationPlan plan, DependencyAnalysisResult instanceAssessment) {
        List<String> errors = new ArrayList<>();

        if (plan == null || plan.getActions() == null) {
            errors.add("Plan or actions are null.");
            return new PlanValidation(false, errors);
        }

        // 1. Check if the requirement is blocked
        if ("BLOCKED".equals(instanceAssessment.getStatus()) && !plan.getActions().isEmpty()) {
            errors.add("Cannot create an executable plan when the instance assessment is BLOCKED.");
        }

        // Collect all known tables and entities from discovery
        List<String> knownEntities = new ArrayList<>();
        String currentIntent = instanceAssessment.getAnalysis() != null ? instanceAssessment.getAnalysis().getIntent() : null;
        if (currentIntent != null) {
            currentIntent = currentIntent.toUpperCase();
        }

        if (instanceAssessment.getExisting() != null) {
            for (Dependency dep : instanceAssessment.getExisting()) {
                if ("ENTITY".equals(dep.getType())) {
                    knownEntities.add(dep.getName());
                }
            }
        }
        
        // Simple Set of allowed known target tables from our MVP scope (e.g., core_company, sn_customerservice_case, sys_user, etc.)
        // A fully robust validator would check the TableDiscoveryService dynamically, but here we enforce evidence explicitly
        Set<String> knownTables = Set.of("core_company", "sys_user", "sys_user_group", "sys_user_has_role", "customer_contact");

        for (ConfigurationAction action : plan.getActions()) {
            // 2. No hallucinated sys_ids
            if (action.getRecordIdentifier() != null && action.getRecordIdentifier().matches("^[0-9a-f]{32}$")) {
                // If it looks like a sys_id, it must be from the existing resolved entities
                // We simplify here: in reality we'd verify the sys_id against the ResolvedEntity object
                boolean foundSysIdInEvidence = false;
                if (action.getEvidence() != null) {
                    for (DocumentationEvidence ev : action.getEvidence()) {
                        if ("INSTANCE".equals(ev.getSourceType()) && ev.getFinding().contains(action.getRecordIdentifier())) {
                            foundSysIdInEvidence = true;
                        }
                    }
                }
                if (!foundSysIdInEvidence) {
                    errors.add("Action step " + action.getStep() + " references a sys_id that has no attached instance evidence.");
                }
            }

            // 3. Known tables (No blind table names)
            if (action.getTable() != null && !action.getTable().isBlank() && !knownTables.contains(action.getTable())) {
                errors.add("Action step " + action.getStep() + " references an unknown table: " + action.getTable());
            }

            // 4. Missing evidence
            if (action.getEvidence() == null || action.getEvidence().isEmpty()) {
                errors.add("Action step " + action.getStep() + " has no evidence attached.");
            }

            // 5. High-risk action without risk classification
            if (action.getRisk() == null || action.getRisk().isBlank()) {
                errors.add("Action step " + action.getStep() + " is missing a risk classification.");
            }

            // 6. Intent matching validation
            if (currentIntent != null) {
                if ("GRANT_TABLE_ACCESS".equals(currentIntent) || "GRANT_ACCESS".equals(currentIntent)) {
                    if ("CREATE_RELATIONSHIP".equals(action.getType()) && "customer_contact".equals(action.getTable())) {
                        errors.add("Action step " + action.getStep() + " intent mismatch: " + currentIntent + " cannot produce CREATE_RELATIONSHIP on customer_contact.");
                    }
                } else if ("CREATE_GROUP".equals(currentIntent) || "CREATE_ASSIGNMENT_GROUP".equals(currentIntent)) {
                    if ("CREATE_RELATIONSHIP".equals(action.getType()) && "customer_contact".equals(action.getTable())) {
                        errors.add("Action step " + action.getStep() + " intent mismatch: " + currentIntent + " cannot produce CREATE_RELATIONSHIP on customer_contact.");
                    }
                } else if ("CREATE_CASE_ON_BEHALF_OF".equals(currentIntent) || "CREATE_CASE".equals(currentIntent)) {
                    if ("CREATE_GROUP".equals(action.getType()) || "CREATE_RECORD".equals(action.getType()) && "sys_user_group".equals(action.getTable())) {
                        errors.add("Action step " + action.getStep() + " intent mismatch: " + currentIntent + " cannot produce group creation.");
                    }
                }
            }

            // 6. Action executable in this phase? (None should be, this phase is read-only plan generation)
            // It's a configuration action plan, which is fine, but it MUST NOT actually execute.
            // The prompt says "No action is executable in this phase". This just means we return the plan, we don't execute it.
            // The validator just ensures the plan is sound.
        }

        return new PlanValidation(errors.isEmpty(), errors);
    }
}
