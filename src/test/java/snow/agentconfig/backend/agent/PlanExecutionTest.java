package snow.agentconfig.backend.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import snow.agentconfig.backend.agent.dto.ConfigurationAction;
import snow.agentconfig.backend.agent.dto.ConfigurationPlanEntity;
import snow.agentconfig.backend.agent.dto.PlanLifecycleStatus;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlanExecutionTest {

    private ConfigurationPlanRepository repository;
    private ServiceNowTableClient tableClient;
    private ConfigurationExecutionService executionService;
    private PlanExecutionController controller;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        repository = new ConfigurationPlanRepository();
        tableClient = mock(ServiceNowTableClient.class);
        objectMapper = new ObjectMapper();
        executionService = new ConfigurationExecutionService(tableClient, objectMapper);
        controller = new PlanExecutionController(repository, executionService);
    }

    private ConfigurationPlanEntity createPendingPlan(String intent, String table, String target) {
        ConfigurationPlanEntity plan = new ConfigurationPlanEntity();
        plan.setId(java.util.UUID.randomUUID().toString());
        plan.setStatus(PlanLifecycleStatus.PENDING_APPROVAL);
        plan.setIntent(intent);
        plan.setCreatedAt(Instant.now());
        
        ConfigurationAction action = new ConfigurationAction();
        action.setStep(1);
        action.setType("CREATE_RECORD");
        action.setTable(table);
        action.setTarget(target);
        
        List<ConfigurationAction> actions = new ArrayList<>();
        actions.add(action);
        plan.setActions(actions);
        
        repository.save(plan);
        return plan;
    }

    @Test
    void testApprovePlan() {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_user_group", "Network Operations");
        
        ResponseEntity<?> response = controller.approvePlan(plan.getId());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        
        ConfigurationPlanEntity updated = repository.findById(plan.getId()).get();
        assertEquals(PlanLifecycleStatus.APPROVED, updated.getStatus());
        assertNotNull(updated.getApprovedAt());
    }

    @Test
    void testExecuteApprovedPlan() throws Exception {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_user_group", "Network Operations");
        plan.setStatus(PlanLifecycleStatus.APPROVED);
        
        // Mock Stale Check
        when(tableClient.searchRecords(eq("sys_user_group"), anyString(), anyString(), eq(1)))
            .thenReturn("{\"result\":[]}");
            
        // Mock Create
        when(tableClient.createRecord(eq("sys_user_group"), anyString()))
            .thenReturn("{\"result\":{\"sys_id\":\"new123\"}}");
            
        // Mock Verify
        when(tableClient.getRecord(eq("sys_user_group"), eq("new123"), anyString()))
            .thenReturn("{\"result\":{\"sys_id\":\"new123\",\"name\":\"Network Operations\"}}");

        ResponseEntity<?> response = controller.executePlan(plan.getId());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        
        ConfigurationPlanEntity executed = (ConfigurationPlanEntity) response.getBody();
        assertEquals(PlanLifecycleStatus.COMPLETED, executed.getStatus());
        assertTrue(executed.getExecutionResult().contains("SUCCESS"));
        
        verify(tableClient, times(1)).createRecord(anyString(), anyString());
    }

    @Test
    void testExecuteWithoutApproval_Fails() {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_user_group", "Network Operations");
        
        ResponseEntity<?> response = controller.executePlan(plan.getId());
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        
        verify(tableClient, never()).createRecord(anyString(), anyString());
    }

    @Test
    void testRejectPlan() {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_user_group", "Network Operations");
        
        ResponseEntity<?> response = controller.rejectPlan(plan.getId(), Map.of("reason", "Not needed"));
        assertEquals(HttpStatus.OK, response.getStatusCode());
        
        ConfigurationPlanEntity updated = repository.findById(plan.getId()).get();
        assertEquals(PlanLifecycleStatus.REJECTED, updated.getStatus());
        
        // Execute should fail
        ResponseEntity<?> execResponse = controller.executePlan(plan.getId());
        assertEquals(HttpStatus.FORBIDDEN, execResponse.getStatusCode());
    }

    @Test
    void testDoubleExecution_IsIdempotent() throws Exception {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_user_group", "Network Operations");
        plan.setStatus(PlanLifecycleStatus.COMPLETED); // Already completed
        
        ResponseEntity<?> response = controller.executePlan(plan.getId());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        
        verify(tableClient, never()).createRecord(anyString(), anyString());
    }

    @Test
    void testInvalidTable_Fails() throws Exception {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_db_object", "Network Operations"); // sys_db_object is not in ALLOWED_TABLES
        plan.setStatus(PlanLifecycleStatus.APPROVED);
        
        ResponseEntity<?> response = controller.executePlan(plan.getId());
        ConfigurationPlanEntity executed = (ConfigurationPlanEntity) response.getBody();
        assertEquals(PlanLifecycleStatus.FAILED, executed.getStatus());
        assertTrue(executed.getFailureReason().contains("is not permitted"));
        
        verify(tableClient, never()).createRecord(anyString(), anyString());
    }

    @Test
    void testInvalidField_Fails() throws Exception {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_user_group", "Network Operations");
        plan.setStatus(PlanLifecycleStatus.APPROVED);
        plan.getActions().get(0).setFields(Map.of("admin", "true")); // admin is not in ALLOWED_FIELDS
        repository.save(plan);
        
        ResponseEntity<?> response = controller.executePlan(plan.getId());
        ConfigurationPlanEntity executed = (ConfigurationPlanEntity) response.getBody();
        assertEquals(PlanLifecycleStatus.FAILED, executed.getStatus());
        assertTrue(executed.getFailureReason().contains("is not permitted"));
        
        verify(tableClient, never()).createRecord(anyString(), anyString());
    }

    @Test
    void testStalePlan_IsRejected() throws Exception {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_GROUP", "sys_user_group", "Network Operations");
        plan.setStatus(PlanLifecycleStatus.APPROVED);
        
        // Mock Stale Check: Record already exists!
        when(tableClient.searchRecords(eq("sys_user_group"), anyString(), anyString(), eq(1)))
            .thenReturn("{\"result\":[{\"sys_id\":\"existing123\"}]}");

        ResponseEntity<?> response = controller.executePlan(plan.getId());
        ConfigurationPlanEntity executed = (ConfigurationPlanEntity) response.getBody();
        assertEquals(PlanLifecycleStatus.STALE, executed.getStatus());
        assertTrue(executed.getFailureReason().contains("already exists"));
        
        verify(tableClient, never()).createRecord(anyString(), anyString());
    }

    @Test
    void testCreateRelationship_Success() throws Exception {
        ConfigurationPlanEntity plan = createPendingPlan("CREATE_RELATIONSHIP", "customer_contact", "Rel");
        plan.setStatus(PlanLifecycleStatus.APPROVED);
        plan.getActions().get(0).setType("CREATE_RELATIONSHIP");
        plan.getActions().get(0).setFields(Map.of("user", "user123", "account", "acc123"));
        repository.save(plan);
        
        when(tableClient.searchRecords(eq("customer_contact"), anyString(), anyString(), eq(1)))
            .thenReturn("{\"result\":[]}");
        when(tableClient.createRecord(eq("customer_contact"), anyString()))
            .thenReturn("{\"result\":{\"sys_id\":\"rel123\"}}");
        when(tableClient.getRecord(eq("customer_contact"), eq("rel123"), anyString()))
            .thenReturn("{\"result\":{\"sys_id\":\"rel123\"}}");

        ResponseEntity<?> response = controller.executePlan(plan.getId());
        ConfigurationPlanEntity executed = (ConfigurationPlanEntity) response.getBody();
        assertEquals(PlanLifecycleStatus.COMPLETED, executed.getStatus());
    }

    @Test
    void testUpdateRecord_Success() throws Exception {
        ConfigurationPlanEntity plan = createPendingPlan("UPDATE_RECORD", "sys_user", "Abel");
        plan.setStatus(PlanLifecycleStatus.APPROVED);
        plan.getActions().get(0).setType("UPDATE_RECORD");
        plan.getActions().get(0).setRecordIdentifier("user123");
        plan.getActions().get(0).setFields(Map.of("name", "Abel Tuter Updated"));
        repository.save(plan);
        
        // Mock getting current record
        when(tableClient.getRecord(eq("sys_user"), eq("user123"), eq("sys_id")))
            .thenReturn("{\"result\":{\"sys_id\":\"user123\"}}"); // returns itself for both pre and post verify
            
        when(tableClient.updateRecord(eq("sys_user"), eq("user123"), anyString()))
            .thenReturn("{\"result\":{\"sys_id\":\"user123\"}}");

        ResponseEntity<?> response = controller.executePlan(plan.getId());
        ConfigurationPlanEntity executed = (ConfigurationPlanEntity) response.getBody();
        assertEquals(PlanLifecycleStatus.COMPLETED, executed.getStatus());
    }
}
