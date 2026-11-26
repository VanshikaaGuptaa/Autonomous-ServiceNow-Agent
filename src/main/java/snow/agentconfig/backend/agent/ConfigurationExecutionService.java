package snow.agentconfig.backend.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.ConfigurationAction;
import snow.agentconfig.backend.agent.dto.ConfigurationPlanEntity;
import snow.agentconfig.backend.agent.dto.PlanLifecycleStatus;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;

import java.util.HashMap;
import java.util.Map;

@Service
public class ConfigurationExecutionService {

    private final ServiceNowTableClient tableClient;
    private final ObjectMapper objectMapper;

    public ConfigurationExecutionService(ServiceNowTableClient tableClient, ObjectMapper objectMapper) {
        this.tableClient = tableClient;
        this.objectMapper = objectMapper;
    }

    private static final java.util.Set<String> ALLOWED_TABLES = java.util.Set.of(
            "sys_user_group", "customer_contact", "sys_user_has_role", "sys_security_acl", "sys_user", "sn_customerservice_case"
    );
    private static final java.util.Set<String> ALLOWED_FIELDS = java.util.Set.of(
            "name", "user", "account", "group", "role", "description"
    );

    public ConfigurationPlanEntity executePlan(ConfigurationPlanEntity plan) throws Exception {
        if (plan.getActions() == null || plan.getActions().isEmpty()) {
            plan.setStatus(PlanLifecycleStatus.COMPLETED);
            plan.setExecutionResult("No actions to execute");
            return plan;
        }

        StringBuilder results = new StringBuilder();
        boolean allSuccess = true;

        for (ConfigurationAction action : plan.getActions()) {
            try {
                String table = action.getTable();
                
                // 1. Validate table
                if (!ALLOWED_TABLES.contains(table)) {
                    throw new RuntimeException("Table " + table + " is not permitted for automated execution.");
                }

                // 2. Validate fields
                Map<String, Object> fields = action.getFields() != null ? action.getFields() : new HashMap<>();
                for (String key : fields.keySet()) {
                    if (!ALLOWED_FIELDS.contains(key)) {
                        throw new RuntimeException("Field '" + key + "' is not permitted for automated execution.");
                    }
                }

                if ("CREATE_RECORD".equals(action.getType())) {
                    executeCreateRecord(action, table, fields, results, plan);
                } else if ("CREATE_RELATIONSHIP".equals(action.getType())) {
                    executeCreateRelationship(action, table, fields, results, plan);
                } else if ("UPDATE_RECORD".equals(action.getType())) {
                    executeUpdateRecord(action, table, fields, results, plan);
                } else {
                    throw new RuntimeException("Unsupported action type: " + action.getType());
                }

                if (plan.getStatus() == PlanLifecycleStatus.STALE || plan.getStatus() == PlanLifecycleStatus.FAILED) {
                    allSuccess = false;
                    return plan;
                }

            } catch (Exception e) {
                allSuccess = false;
                plan.setStatus(PlanLifecycleStatus.FAILED);
                plan.setFailureReason("Action step " + action.getStep() + " failed: " + e.getMessage());
                return plan;
            }
        }

        plan.setStatus(allSuccess ? PlanLifecycleStatus.COMPLETED : PlanLifecycleStatus.PARTIALLY_COMPLETED);
        plan.setExecutionResult(results.toString());
        return plan;
    }

    private void executeCreateRecord(ConfigurationAction action, String table, Map<String, Object> fields, StringBuilder results, ConfigurationPlanEntity plan) throws Exception {
        String target = action.getTarget();
        
        // STALE CHECK
        String query = "name=" + target; 
        String searchResponse = tableClient.searchRecords(table, query, "sys_id,name", 1);
        
        JsonNode searchJson = objectMapper.readTree(searchResponse);
        JsonNode records = searchJson.path("result");
        
        if (records.isArray() && records.size() > 0) {
            plan.setStatus(PlanLifecycleStatus.STALE);
            plan.setFailureReason("STALE PLAN: Record '" + target + "' already exists in table " + table + ". Replan required.");
            return;
        }

        // EXECUTE POST
        if (!fields.containsKey("name")) {
            fields.put("name", target); // fallback for legacy tests
        }
        
        String requestBody = objectMapper.writeValueAsString(fields);
        String createResponse = tableClient.createRecord(table, requestBody);
        
        JsonNode createJson = objectMapper.readTree(createResponse);
        JsonNode createdRecord = createJson.path("result");
        
        if (createdRecord.isMissingNode() || !createdRecord.has("sys_id")) {
            throw new RuntimeException("Creation failed: no sys_id returned");
        }
        
        String newSysId = createdRecord.path("sys_id").asText();
        
        // VERIFY GET
        String verifyResponse = tableClient.getRecord(table, newSysId, "sys_id,name");
        JsonNode verifyJson = objectMapper.readTree(verifyResponse);
        JsonNode verifiedRecord = verifyJson.path("result");
        
        if (verifiedRecord.isMissingNode() || !verifiedRecord.path("sys_id").asText().equals(newSysId)) {
            throw new RuntimeException("Verification failed: Could not fetch created record " + newSysId);
        }
        
        results.append("Action step ").append(action.getStep()).append(" SUCCESS. Created sys_id: ").append(newSysId).append("\n");
    }

    private void executeCreateRelationship(ConfigurationAction action, String table, Map<String, Object> fields, StringBuilder results, ConfigurationPlanEntity plan) throws Exception {
        if (!fields.containsKey("user") || !fields.containsKey("account")) {
            throw new RuntimeException("CREATE_RELATIONSHIP requires both 'user' and 'account' fields to be resolved.");
        }
        
        String userId = fields.get("user").toString();
        String accountId = fields.get("account").toString();

        // STALE CHECK
        String query = "user=" + userId + "^account=" + accountId; 
        String searchResponse = tableClient.searchRecords(table, query, "sys_id", 1);
        
        JsonNode searchJson = objectMapper.readTree(searchResponse);
        JsonNode records = searchJson.path("result");
        
        if (records.isArray() && records.size() > 0) {
            plan.setStatus(PlanLifecycleStatus.STALE);
            plan.setFailureReason("STALE PLAN: Relationship already exists in table " + table + ". Replan required.");
            return;
        }

        // EXECUTE POST
        String requestBody = objectMapper.writeValueAsString(fields);
        String createResponse = tableClient.createRecord(table, requestBody);
        
        JsonNode createJson = objectMapper.readTree(createResponse);
        JsonNode createdRecord = createJson.path("result");
        
        if (createdRecord.isMissingNode() || !createdRecord.has("sys_id")) {
            throw new RuntimeException("Creation failed: no sys_id returned");
        }
        
        String newSysId = createdRecord.path("sys_id").asText();
        
        // VERIFY GET
        String verifyResponse = tableClient.getRecord(table, newSysId, "sys_id,user,account");
        JsonNode verifyJson = objectMapper.readTree(verifyResponse);
        JsonNode verifiedRecord = verifyJson.path("result");
        
        if (verifiedRecord.isMissingNode() || !verifiedRecord.path("sys_id").asText().equals(newSysId)) {
            throw new RuntimeException("Verification failed: Could not fetch created record " + newSysId);
        }
        
        results.append("Action step ").append(action.getStep()).append(" SUCCESS. Created relationship sys_id: ").append(newSysId).append("\n");
    }

    private void executeUpdateRecord(ConfigurationAction action, String table, Map<String, Object> fields, StringBuilder results, ConfigurationPlanEntity plan) throws Exception {
        String sysId = action.getRecordIdentifier();
        if (sysId == null || sysId.isBlank()) {
            throw new RuntimeException("UPDATE_RECORD requires a valid recordIdentifier (sys_id).");
        }

        // RE-CHECK CURRENT VALUE (to ensure it hasn't changed since planning)
        // For MVP, we check if the record exists at all, and ideally we'd check if original fields match.
        // We'll just verify it exists for now.
        String currentResponse = tableClient.getRecord(table, sysId, "sys_id");
        JsonNode currentJson = objectMapper.readTree(currentResponse);
        JsonNode currentRecord = currentJson.path("result");
        
        if (currentRecord.isMissingNode() || !currentRecord.path("sys_id").asText().equals(sysId)) {
            plan.setStatus(PlanLifecycleStatus.STALE);
            plan.setFailureReason("STALE PLAN: Record " + sysId + " no longer exists or could not be fetched.");
            return;
        }

        // EXECUTE PUT
        String requestBody = objectMapper.writeValueAsString(fields);
        String updateResponse = tableClient.updateRecord(table, sysId, requestBody);
        
        JsonNode updateJson = objectMapper.readTree(updateResponse);
        JsonNode updatedRecord = updateJson.path("result");
        
        if (updatedRecord.isMissingNode() || !updatedRecord.has("sys_id")) {
            throw new RuntimeException("Update failed: invalid response");
        }
        
        // VERIFY GET
        String verifyResponse = tableClient.getRecord(table, sysId, "sys_id");
        JsonNode verifyJson = objectMapper.readTree(verifyResponse);
        JsonNode verifiedRecord = verifyJson.path("result");
        
        if (verifiedRecord.isMissingNode() || !verifiedRecord.path("sys_id").asText().equals(sysId)) {
            throw new RuntimeException("Verification failed: Could not fetch updated record " + sysId);
        }
        
        results.append("Action step ").append(action.getStep()).append(" SUCCESS. Updated sys_id: ").append(sysId).append("\n");
    }
}
