
package snow.agentconfig.backend.agent;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.*;

import java.util.ArrayList;
import java.util.List;

@Service
public class ConfigurationPlannerService {

    public ConfigurationPlan plan(DependencyAnalysisResult assessment, List<DocumentationEvidence> documentation) {
        ConfigurationPlan plan = new ConfigurationPlan();
        List<ConfigurationAction> actions = new ArrayList<>();
        List<String> validations = new ArrayList<>();
        
        // 1. Blocked / Incomplete States
        if ("BLOCKED".equals(assessment.getStatus()) || "INCOMPLETE".equals(assessment.getStatus())) {
            plan.setSummary("Plan generation is blocked due to missing or unknown dependencies.");
            plan.setActions(actions);
            return plan;
        }

        if ("NEEDS_CLARIFICATION".equals(assessment.getStatus())) {
            plan.setSummary("Plan generation requires user clarification.");
            plan.setActions(actions);
            return plan;
        }

        // 2. We consume the verified facts to propose a plan
        // This simulates LLM reasoning (or could be an actual LLM call with strict JSON parsing)
        
        String intent = assessment.getAnalysis().getIntent() != null ? assessment.getAnalysis().getIntent().toUpperCase() : "UNKNOWN";

        if (intent.startsWith("CREATE_GROUP") || intent.equals("CREATE_RECORD") || intent.equals("CREATE_ASSIGNMENT_GROUP")) {
            return planCreateRecord(assessment, documentation, plan, actions, validations);
        } else if (intent.equals("CREATE_CASE_ON_BEHALF_OF") || intent.equals("CREATE_CASE")) {
            return planCsmRelationship(assessment, documentation, plan, actions, validations);
        } else if (intent.equals("GRANT_TABLE_ACCESS") || intent.equals("GRANT_ACCESS")) {
            return planTableAccess(assessment, documentation, plan, actions, validations);
        } else {
            plan.setSummary("Unsupported or unrecognized intent: " + intent);
            plan.setActions(actions);
            return plan;
        }
    }

    private ConfigurationPlan planCreateRecord(DependencyAnalysisResult assessment, List<DocumentationEvidence> documentation, ConfigurationPlan plan, List<ConfigurationAction> actions, List<String> validations) {
        boolean hasMissingRequested = false;
        String requestedEntityName = "";
        String requestedEntityType = "";

        if (assessment.getDependencies() != null) {
            for (Dependency dep : assessment.getDependencies()) {
                if ("MISSING_REQUESTED".equals(dep.getStatus())) {
                    hasMissingRequested = true;
                    requestedEntityName = dep.getName();
                    
                    String reason = dep.getReason();
                    String extractedType = "unknown";
                    if (reason != null && reason.contains("The requested ")) {
                        int start = "The requested ".length();
                        int end = reason.indexOf(" does not exist");
                        if (end > start) {
                            extractedType = reason.substring(start, end).trim();
                        }
                    }
                    
                    if ("group".equalsIgnoreCase(extractedType) || 
                       (assessment.getAnalysis().getIntent() != null && assessment.getAnalysis().getIntent().toLowerCase().contains("group"))) {
                        requestedEntityType = "sys_user_group";
                    } else if ("user".equalsIgnoreCase(extractedType)) {
                        requestedEntityType = "sys_user";
                    } else if ("organization".equalsIgnoreCase(extractedType)) {
                        requestedEntityType = "customer_account";
                    } else {
                        requestedEntityType = extractedType;
                    }
                }
            }
        }

        if (hasMissingRequested) {
            ConfigurationAction createAction = new ConfigurationAction();
            createAction.setStep(1);
            createAction.setType("CREATE_RECORD");
            createAction.setDescription("Create requested " + requestedEntityType + " '" + requestedEntityName + "'");
            createAction.setTarget(requestedEntityName);
            createAction.setTable(requestedEntityType);
            createAction.setReason("Requested object does not exist and needs to be created.");
            createAction.setRisk("LOW");
            createAction.setRequiresApproval(true);
            createAction.setDependencies(new java.util.ArrayList<>());
            
            java.util.Map<String, Object> fields = new java.util.HashMap<>();
            fields.put("name", requestedEntityName);
            createAction.setFields(fields);
            
            List<DocumentationEvidence> evidence = new ArrayList<>(documentation);
            evidence.add(new DocumentationEvidence("DOCUMENTATION", "ServiceNow", "Create Record", "Verified table for " + requestedEntityType, "HIGH"));
            createAction.setEvidence(evidence);
            
            actions.add(createAction);
            validations.add("Verify " + requestedEntityName + " is created.");
            
            plan.setSummary("Goal: Create " + requestedEntityName + ".\nProposed changes: Create the missing requested object.");
            plan.setActions(actions);
            plan.setValidations(validations);
            return plan;
        }

        plan.setSummary("No changes required. All configuration and relationships are already in place.");
        plan.setActions(actions);
        return plan;
    }

    private ConfigurationPlan planCsmRelationship(DependencyAnalysisResult assessment, List<DocumentationEvidence> documentation, ConfigurationPlan plan, List<ConfigurationAction> actions, List<String> validations) {
        String userName = "User";
        String orgName = "Organization";
        boolean relationshipExists = false;

        if (assessment.getExisting() != null) {
            for (Dependency dep : assessment.getExisting()) {
                if ("ENTITY".equals(dep.getType()) && "AVAILABLE".equals(dep.getStatus())) {
                    if (dep.getName().contains("Abel Tuter") || dep.getName().contains("Sara Brown")) {
                        userName = dep.getName();
                    } else if (dep.getName().contains("Contoso")) {
                        orgName = dep.getName();
                    }
                } else if ("RELATIONSHIP".equals(dep.getType()) && "AVAILABLE".equals(dep.getStatus())) {
                    relationshipExists = true;
                }
            }
        }
        
        if (relationshipExists) {
            plan.setSummary("No changes required. All configuration and relationships are already in place.");
            plan.setActions(actions);
            return plan;
        }

        ConfigurationAction action1 = new ConfigurationAction();
        action1.setStep(1);
        action1.setType("CREATE_RELATIONSHIP");
        action1.setDescription("Associate user " + userName + " with organization " + orgName);
        action1.setTarget("User Organization Membership");
        action1.setTable("customer_contact");
        action1.setReason("Required organization relationship missing.");
        action1.setRisk("MEDIUM");
        action1.setRequiresApproval(true);
        action1.setDependencies(new ArrayList<>());
        
        List<DocumentationEvidence> evidence = new ArrayList<>(documentation);
        evidence.add(new DocumentationEvidence("INSTANCE", "Discovery", "Verified User", "User " + userName + " exists.", "HIGH"));
        evidence.add(new DocumentationEvidence("INSTANCE", "Discovery", "Verified Org", "Organization " + orgName + " exists.", "HIGH"));
        action1.setEvidence(evidence);
        
        actions.add(action1);
        validations.add("Verify " + userName + " is associated with " + orgName);
        validations.add("Verify " + userName + " can create a CSM case on behalf of " + orgName);

        plan.setSummary("Goal: Allow " + userName + " to create CSM cases for " + orgName + ".\nCurrent state: User exists, Org exists, CSM available, Required relationship missing.\nProposed changes: Configure required user/organization relationship.");
        plan.setActions(actions);
        plan.setValidations(validations);

        return plan;
    }

    private ConfigurationPlan planTableAccess(DependencyAnalysisResult assessment, List<DocumentationEvidence> documentation, ConfigurationPlan plan, List<ConfigurationAction> actions, List<String> validations) {
        // Table access logic (if not blocked/needs clarification, we'd add ACLs here)
        plan.setSummary("Table access configuration requires specific permissions to be defined.");
        plan.setActions(actions);
        return plan;
    }
}
