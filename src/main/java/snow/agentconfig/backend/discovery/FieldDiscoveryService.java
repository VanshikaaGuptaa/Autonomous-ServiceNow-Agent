package snow.agentconfig.backend.discovery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;
import java.util.*;

/**
 * Service for discovering fields of a ServiceNow table via the sys_dictionary table.
 * Includes inherited fields from parent tables (super_class hierarchy).
 */
@Service
public class FieldDiscoveryService {

    private final ServiceNowTableClient tableClient;
    private final ObjectMapper objectMapper;

    public FieldDiscoveryService(ServiceNowTableClient tableClient, ObjectMapper objectMapper) {
        this.tableClient = tableClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Build the inheritance hierarchy for a table: child -> parent -> grand‑parent …
     * Stops when super_class is empty or when a cycle is detected.
     */
    private List<String> buildHierarchy(String tableName) {
        List<String> hierarchy = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        String current = tableName;
        while (current != null && !current.isBlank() && !visited.contains(current)) {
            hierarchy.add(current);
            visited.add(current);
            // Fetch super_class for the current table
            String query = "name=" + current;
            String fields = "name,super_class";
            String json = tableClient.searchRecords("sys_db_object", query, fields, 1);
            try {
                JsonNode root = objectMapper.readTree(json);
                JsonNode result = root.path("result");
                JsonNode record = null;
                if (result.isArray() && result.size() > 0) {
                    record = result.get(0);
                } else if (result.isObject()) {
                    record = result;
                }
                if (record != null) {
                    JsonNode superNode = record.path("super_class");
                    String parent = null;
                    if (superNode.isObject()) {
                        // Prefer display_value (parent table name), fallback to value (sys_id)
                        parent = superNode.path("display_value").asText();
                        if (parent == null || parent.isBlank()) {
                            parent = superNode.path("value").asText();
                        }
                    } else {
                        parent = superNode.asText();
                    }

                    current = (parent != null && !parent.isBlank()) ? parent : null;
                } else {
                    current = null;
                }
            } catch (Exception e) {
                // Parsing failure – treat as no further parent
                current = null;
            }
        }
        return hierarchy;
    }

    /**
     * Search fields for a given table, including inherited fields.
     *
     * @param tableName the technical name of the table (e.g., "incident")
     * @param q optional search term that matches element (field name) or column_label (field label)
     * @param limit maximum number of results (default 20)
     * @return raw JSON string containing merged field definitions.
     */
    public String searchFields(String tableName, String q, int limit) {
        List<String> hierarchy = buildHierarchy(tableName);
        // Preserve order: child first, then ancestors – child definitions win on duplicates.
        Set<String> seenElements = new HashSet<>();
        List<JsonNode> merged = new ArrayList<>();
        String fields = "sys_id,name,element,column_label,internal_type,reference,mandatory,read_only,max_length,active";
        for (String tbl : hierarchy) {
            String query = "name=" + tbl;
            if (q != null && !q.isBlank()) {
                query += "^elementLIKE" + q + "^ORcolumn_labelLIKE" + q;
            }
            String json = tableClient.searchRecords("sys_dictionary", query, fields, limit);
            try {
                JsonNode root = objectMapper.readTree(json);
                JsonNode result = root.path("result");
                if (result.isArray()) {
                    for (JsonNode node : result) {
                        String element = node.path("element").asText();
                        if (!seenElements.contains(element)) {
                            // add defined_on attribute
                            ((ObjectNode) node).put("defined_on", tbl);
                            merged.add(node);
                            seenElements.add(element);
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        // Apply limit after merging
        List<JsonNode> limited = merged.subList(0, Math.min(limit, merged.size()));
        try {
            ObjectNode resultNode = objectMapper.createObjectNode();
            resultNode.set("result", objectMapper.valueToTree(limited));
            return objectMapper.writeValueAsString(resultNode);
        } catch (Exception e) {
            return "{}";
        }
    }

    /**
     * Retrieve a single field definition for a given table, including inherited fields.
     * Returns the most specific definition (child overrides parent).
     */
    public String getField(String tableName, String fieldName) {
        List<String> hierarchy = buildHierarchy(tableName);
        String fields = "sys_id,name,element,column_label,internal_type,reference,mandatory,read_only,max_length,active";
        for (String tbl : hierarchy) {
            String query = "name=" + tbl + "^element=" + fieldName;
            String json = tableClient.searchRecords("sys_dictionary", query, fields, 1);
            try {
                JsonNode root = objectMapper.readTree(json);
                JsonNode result = root.path("result");
                if (result.isArray() && result.size() > 0) {
                    JsonNode node = result.get(0);
                    ((ObjectNode) node).put("defined_on", tbl);
                    ObjectNode wrapper = objectMapper.createObjectNode();
                    wrapper.set("result", objectMapper.createArrayNode().add(node));
                    return objectMapper.writeValueAsString(wrapper);
                }
            } catch (Exception ignored) {}
        }
        return "{\"result\":[]}";
    }
}
