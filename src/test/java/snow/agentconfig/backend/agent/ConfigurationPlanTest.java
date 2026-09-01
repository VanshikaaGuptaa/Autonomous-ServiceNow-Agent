package snow.agentconfig.backend.agent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import snow.agentconfig.backend.agent.dto.*;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigurationPlanTest {

    private ConfigurationPlannerService plannerService;
    private PlanValidator planValidator;

    @BeforeEach
    void setUp() {
        plannerService = new ConfigurationPlannerService();
        planValidator = new PlanValidator();
    }

    private DependencyAnalysisResult createAssessment(String status) {
        DependencyAnalysisResult result = new DependencyAnalysisResult();
        RequirementAnalysis analysis = new RequirementAnalysis();
        analysis.setIntent("CREATE_RECORD");
        result.setAnalysis(analysis);
        result.setStatus(status);
        result.setDomain("CSM");
        result.setExisting(new ArrayList<>());
        result.setDependencies(new ArrayList<>());
        result.setBlockers(new ArrayList<>());
        
        if ("READY".equals(status)) {
            result.getExisting().add(new Dependency("ENTITY", "Sara Brown", "AVAILABLE", "Verified"));
            result.getExisting().add(new Dependency("ENTITY", "Contoso Ltd.", "AVAILABLE", "Verified"));
            result.getExisting().add(new Dependency("CAPABILITY", "CSM", "AVAILABLE", "Verified"));
        }
        return result;
    }

    @Test
    void testMockedHappyPath_ProducesPlan() {
        DependencyAnalysisResult assessment = createAssessment("READY");
        assessment.getAnalysis().setIntent("CREATE_CASE_ON_BEHALF_OF");
        List<DocumentationEvidence> docs = List.of(new DocumentationEvidence("DOCUMENTATION", "ServiceNow", "Role Check", "User needs role", "HIGH"));

        ConfigurationPlan plan = plannerService.plan(assessment, docs);

        assertFalse(plan.getActions().isEmpty());
        assertEquals(1, plan.getActions().size());
        
        PlanValidation validation = planValidator.validate(plan, assessment);
        assertTrue(validation.isValid(), "Plan should be valid: " + String.join(", ", validation.getErrors()));
    }

    @Test
    void testMockedAlreadyConfiguredPath_ProducesEmptyPlan() {
        DependencyAnalysisResult assessment = createAssessment("READY");
        assessment.getAnalysis().setIntent("CREATE_CASE_ON_BEHALF_OF");
        assessment.getExisting().add(new Dependency("RELATIONSHIP", "User Organization Membership", "AVAILABLE", "Verified"));

        ConfigurationPlan plan = plannerService.plan(assessment, new ArrayList<>());

        assertTrue(plan.getActions().isEmpty());
        assertEquals("No changes required. All configuration and relationships are already in place.", plan.getSummary());
    }

    @Test
    void testMissingRequestedEntity_ProducesCreatePlan() {
        DependencyAnalysisResult assessment = createAssessment("READY");
        // Remove one of the existing and add as missing requested
        assessment.getDependencies().add(new Dependency("ENTITY", "Network Incidents", "MISSING_REQUESTED", "To be created"));

        ConfigurationPlan plan = plannerService.plan(assessment, new ArrayList<>());

        assertFalse(plan.getActions().isEmpty());
        assertEquals("CREATE_RECORD", plan.getActions().get(0).getType());
    }

    @Test
    void testUpdateNonexistentEntity_ProducesBlocked() {
        DependencyAnalysisResult assessment = createAssessment("BLOCKED");
        // Force the intent to UPDATE
        assessment.getAnalysis().setIntent("UPDATE_GROUP");
        // Mark the target as missing, but since it's an UPDATE, it should block
        assessment.getDependencies().add(new Dependency("ENTITY", "Network Operations", "MISSING", "The group could not be resolved in the target instance."));
        assessment.getBlockers().add("Group 'Network Operations' not found.");
        assessment.setCanExecute(false);

        ConfigurationPlan plan = plannerService.plan(assessment, new ArrayList<>());

        assertTrue(plan.getActions().isEmpty());
        assertEquals("Plan generation is blocked due to missing or unknown dependencies.", plan.getSummary());
    }

    @Test
    void testBlockedPath_ProducesEmptyPlan() {
        DependencyAnalysisResult assessment = createAssessment("BLOCKED");

        ConfigurationPlan plan = plannerService.plan(assessment, new ArrayList<>());

        assertTrue(plan.getActions().isEmpty());
        assertEquals("Plan generation is blocked due to missing or unknown dependencies.", plan.getSummary());
    }

    @Test
    void testAmbiguousPath_ProducesEmptyPlan() {
        DependencyAnalysisResult assessment = createAssessment("NEEDS_CLARIFICATION");

        ConfigurationPlan plan = plannerService.plan(assessment, new ArrayList<>());

        assertTrue(plan.getActions().isEmpty());
        assertEquals("Plan generation requires user clarification.", plan.getSummary());
    }

    @Test
    void testPlanSafety_RejectsUnknownTable() {
        DependencyAnalysisResult assessment = createAssessment("READY");
        ConfigurationPlan plan = new ConfigurationPlan();
        ConfigurationAction action = new ConfigurationAction();
        action.setStep(1);
        action.setTable("unknown_table"); // not in allowed MVP set
        action.setRisk("LOW");
        action.setEvidence(List.of(new DocumentationEvidence("INSTANCE", "Test", "Test", "sys_id_12345", "HIGH")));
        plan.setActions(List.of(action));

        PlanValidation validation = planValidator.validate(plan, assessment);
        assertFalse(validation.isValid());
        assertTrue(validation.getErrors().stream().anyMatch(e -> e.contains("unknown table")));
    }

    @Test
    void testPlanSafety_RejectsMissingEvidence() {
        DependencyAnalysisResult assessment = createAssessment("READY");
        ConfigurationPlan plan = new ConfigurationPlan();
        ConfigurationAction action = new ConfigurationAction();
        action.setStep(1);
        action.setTable("sys_user");
        action.setRisk("LOW");
        action.setEvidence(null); // Missing evidence
        plan.setActions(List.of(action));

        PlanValidation validation = planValidator.validate(plan, assessment);
        assertFalse(validation.isValid());
        assertTrue(validation.getErrors().stream().anyMatch(e -> e.contains("no evidence attached")));
    }

    @Test
    void testPlanSafety_RejectsMissingRisk() {
        DependencyAnalysisResult assessment = createAssessment("READY");
        ConfigurationPlan plan = new ConfigurationPlan();
        ConfigurationAction action = new ConfigurationAction();
        action.setStep(1);
        action.setTable("sys_user");
        action.setRisk(null); // Missing risk
        action.setEvidence(List.of(new DocumentationEvidence("DOCUMENTATION", "Test", "Test", "Test", "HIGH")));
        plan.setActions(List.of(action));

        PlanValidation validation = planValidator.validate(plan, assessment);
        assertFalse(validation.isValid());
        assertTrue(validation.getErrors().stream().anyMatch(e -> e.contains("missing a risk classification")));
    }

    @Test
    void testSequentialIsolation_PreventsContamination() {
        // Request 1: CSM Case
        DependencyAnalysisResult assessment1 = createAssessment("READY");
        assessment1.getAnalysis().setIntent("CREATE_CASE_ON_BEHALF_OF");
        ConfigurationPlan plan1 = plannerService.plan(assessment1, new ArrayList<>());
        assertTrue(plan1.getActions().stream().anyMatch(a -> "CREATE_RELATIONSHIP".equals(a.getType())));

        // Request 2: Group Creation
        DependencyAnalysisResult assessment2 = createAssessment("READY");
        assessment2.getAnalysis().setIntent("CREATE_GROUP");
        assessment2.getDependencies().add(new Dependency("ENTITY", "Change Management", "MISSING_REQUESTED", "To be created"));
        ConfigurationPlan plan2 = plannerService.plan(assessment2, new ArrayList<>());
        assertTrue(plan2.getActions().stream().allMatch(a -> "CREATE_RECORD".equals(a.getType())));
        assertFalse(plan2.getActions().stream().anyMatch(a -> "CREATE_RELATIONSHIP".equals(a.getType())));

        // Request 3: Access
        DependencyAnalysisResult assessment3 = createAssessment("NEEDS_CLARIFICATION");
        assessment3.getAnalysis().setIntent("GRANT_TABLE_ACCESS");
        ConfigurationPlan plan3 = plannerService.plan(assessment3, new ArrayList<>());
        assertTrue(plan3.getActions().isEmpty());
    }

    @Test
    void testPlanSafety_RejectsIntentMismatch() {
        DependencyAnalysisResult assessment = createAssessment("READY");
        assessment.getAnalysis().setIntent("GRANT_TABLE_ACCESS");
        
        ConfigurationPlan plan = new ConfigurationPlan();
        ConfigurationAction action = new ConfigurationAction();
        action.setStep(1);
        action.setType("CREATE_RELATIONSHIP");
        action.setTable("customer_contact");
        action.setRisk("LOW");
        action.setEvidence(List.of(new DocumentationEvidence("DOCUMENTATION", "Test", "Test", "Test", "HIGH")));
        plan.setActions(List.of(action));

        PlanValidation validation = planValidator.validate(plan, assessment);
        assertFalse(validation.isValid());
        assertTrue(validation.getErrors().stream().anyMatch(e -> e.contains("intent mismatch")));
    }
}
