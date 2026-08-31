package snow.agentconfig.backend.discovery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;

/**
 * Handles discovery of reference relationships for ServiceNow fields.
 * <p>
 * All logic re‑uses existing {@link FieldDiscoveryService} to obtain field definitions
 * (including inherited fields) and {@link ServiceNowTableClient} to fetch reference
 * table metadata. Errors are reported via {@link ResponseStatusException} so that the
 * controller can return proper HTTP status codes.
 */
@Service
public class ReferenceDiscoveryService {

    private final FieldDiscoveryService fieldDiscoveryService;
    private final ServiceNowTableClient tableClient;
    private final ObjectMapper objectMapper;

    public ReferenceDiscoveryService(FieldDiscoveryService fieldDiscoveryService,
                                    ServiceNowTableClient tableClient,
                                    ObjectMapper objectMapper) {
        this.fieldDiscoveryService = fieldDiscoveryService;
        this.tableClient = tableClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Returns metadata about the reference relationship of a field.
     */
    public String getReferenceInfo(String sourceTable, String sourceField) {
        // 1️⃣ Resolve the source field (including inheritance)
        String fieldJson = fieldDiscoveryService.getField(sourceTable, sourceField);
        JsonNode fieldRoot;
        try {
            fieldRoot = objectMapper.readTree(fieldJson);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to parse field information", e);
        }
        JsonNode fieldNode = fieldRoot.path("result").path(0);
        if (fieldNode.isMissingNode() || fieldNode.isNull()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Field `" + sourceField + "` not found on table `" + sourceTable + "`");
        }
        // Extract reference table name (may be object or plain string)
        JsonNode refNode = fieldNode.path("reference");
        String referenceTable;
        if (refNode.isObject()) {
            // Prefer the 'value' field (technical name), fallback to display_value
            referenceTable = refNode.path("value").asText();
            if (referenceTable == null || referenceTable.isBlank()) {
                referenceTable = refNode.path("display_value").asText();
            }
        } else {
            referenceTable = refNode.asText();
        }
        // If we only have a label (e.g., "User"), resolve to technical table name via sys_db_object
        if (referenceTable != null && !referenceTable.toLowerCase().startsWith("sys_")) {
            String labelQuery = "label=" + referenceTable;
            String labelJson = tableClient.searchRecords("sys_db_object", labelQuery, "name", 1);
            try {
                JsonNode labelRoot = objectMapper.readTree(labelJson);
                JsonNode labelNode = labelRoot.path("result").path(0);
                if (!labelNode.isMissingNode() && !labelNode.isNull()) {
                    String resolvedName = labelNode.path("name").asText();
                    if (resolvedName != null && !resolvedName.isBlank()) {
                        referenceTable = resolvedName;
                    }
                }
            } catch (Exception ignored) {}
        }
        if (referenceTable == null || referenceTable.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Field `" + sourceField + "` on table `" + sourceTable + "` is not a Reference field");
        }
        String definedOn = fieldNode.path("defined_on").asText();

        // 2️⃣ Fetch reference‑table metadata (label, sys_id, super_class)
        String query = "name=" + referenceTable;
        String fields = "sys_id,label,super_class";
        String refJson = tableClient.searchRecords("sys_db_object", query, fields, 1);
        JsonNode refRoot;
        try {
            refRoot = objectMapper.readTree(refJson);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to parse reference table information", e);
        }
        JsonNode refResultNode = refRoot.path("result").path(0);
        if (refResultNode.isMissingNode() || refResultNode.isNull()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Referenced table `" + referenceTable + "` not found");
        }
        String refLabel = refResultNode.path("label").asText();
        String refSysId = refResultNode.path("sys_id").asText();
        String refSuper = refResultNode.path("super_class").asText();

        // 3️⃣ Assemble the response JSON
        ObjectNode response = objectMapper.createObjectNode();
        ObjectNode src = response.putObject("source");
        src.put("table", sourceTable);
        src.put("field", sourceField);
        src.put("defined_on", definedOn);
        src.put("is_reference", true);

        ObjectNode ref = response.putObject("reference");
        ref.put("table", referenceTable);
        ref.put("label", refLabel);
        ref.put("sys_id", refSysId);
        ref.put("super_class", refSuper);

        try {
            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to serialize reference info", e);
        }
    }

    /**
     * Returns the list of fields for the referenced table.
     */
    public String getReferenceFields(String sourceTable, String sourceField, String q, int limit) {
        // Resolve reference table first (re‑uses same validation as getReferenceInfo)
        String referenceTable = resolveReferenceTable(sourceTable, sourceField);
        // Delegate to existing field discovery for the target table
        return fieldDiscoveryService.searchFields(referenceTable, q, limit);
    }

    /**
     * Returns a single field from the referenced table.
     */
    public String getReferenceField(String sourceTable, String sourceField, String referenceField) {
        String referenceTable = resolveReferenceTable(sourceTable, sourceField);
        return fieldDiscoveryService.getField(referenceTable, referenceField);
    }

    /**
     * Helper that validates the source field is a reference and returns the target table name.
     */
    private String resolveReferenceTable(String sourceTable, String sourceField) {
        String fieldJson = fieldDiscoveryService.getField(sourceTable, sourceField);
        JsonNode fieldRoot;
        try {
            fieldRoot = objectMapper.readTree(fieldJson);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to parse field information", e);
        }
        JsonNode fieldNode = fieldRoot.path("result").path(0);
        if (fieldNode.isMissingNode() || fieldNode.isNull()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Field `" + sourceField + "` not found on table `" + sourceTable + "`");
        }
        // The reference table may be a simple string or an object with a 'value' field.
        // Resolve reference table name, handling display label case
        JsonNode refNode = fieldNode.path("reference");
        String referenceTable;
        if (refNode.isObject()) {
            referenceTable = refNode.path("value").asText();
            if (referenceTable == null || referenceTable.isBlank()) {
                referenceTable = refNode.path("display_value").asText();
            }
        } else {
            referenceTable = refNode.asText();
        }
        // If we only have a label, look up the real table name
        if (referenceTable != null && !referenceTable.toLowerCase().startsWith("sys_")) {
            String labelQuery = "label=" + referenceTable;
            String labelJson = tableClient.searchRecords("sys_db_object", labelQuery, "name", 1);
            try {
                JsonNode labelRoot = objectMapper.readTree(labelJson);
                JsonNode labelNode = labelRoot.path("result").path(0);
                if (!labelNode.isMissingNode() && !labelNode.isNull()) {
                    String resolved = labelNode.path("name").asText();
                    if (resolved != null && !resolved.isBlank()) {
                        referenceTable = resolved;
                    }
                }
            } catch (Exception ignored) {}
        }
        if (referenceTable == null || referenceTable.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Field `" + sourceField + "` on table `" + sourceTable + "` is not a Reference field");
        }
        return referenceTable;
    }
}
