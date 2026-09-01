package snow.agentconfig.backend.discovery;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.EntityDto;
import snow.agentconfig.backend.agent.dto.InstanceAwareRequirement;
import snow.agentconfig.backend.agent.dto.MatchRecord;
import snow.agentconfig.backend.agent.dto.RequirementAnalysis;
import snow.agentconfig.backend.agent.dto.ResolutionStatus;
import snow.agentconfig.backend.agent.dto.ResolvedEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Iterator;

@Service
public class InstanceRequirementDiscoveryService {

    private final UserDiscoveryService userDiscoveryService;
    private final OrganizationDiscoveryService organizationDiscoveryService;
    private final GroupDiscoveryService groupDiscoveryService;
    private final TableDiscoveryService tableDiscoveryService;
    private final ObjectMapper objectMapper;

    public InstanceRequirementDiscoveryService(
            UserDiscoveryService userDiscoveryService,
            OrganizationDiscoveryService organizationDiscoveryService,
            GroupDiscoveryService groupDiscoveryService,
            TableDiscoveryService tableDiscoveryService,
            ObjectMapper objectMapper
    ) {
        this.userDiscoveryService = userDiscoveryService;
        this.organizationDiscoveryService = organizationDiscoveryService;
        this.groupDiscoveryService = groupDiscoveryService;
        this.tableDiscoveryService = tableDiscoveryService;
        this.objectMapper = objectMapper;
    }

    public InstanceAwareRequirement discoverRequirement(RequirementAnalysis analysis) {
        Map<String, ResolvedEntity> resolvedEntities = new HashMap<>();

        if (analysis != null && analysis.getEntities() != null) {
            for (Map.Entry<String, EntityDto> entry : analysis.getEntities().entrySet()) {
                String entityType = entry.getKey();
                EntityDto entity = entry.getValue();

                if (entity == null || entity.getName() == null || entity.getName().isBlank()) {
                    continue;
                }

                String queryName = entity.getName();
                ResolvedEntity resolved = null;

                try {
                    switch (entityType.toLowerCase()) {
                        case "user":
                            String userJson = userDiscoveryService.searchUsers(queryName, 5);
                            resolved = parseDiscoveryResult(queryName, userJson);
                            break;
                        case "organization":
                            if ("CSM".equalsIgnoreCase(analysis.getDomain())) {
                                String orgJson = organizationDiscoveryService.searchOrganizations(queryName, 5);
                                resolved = parseDiscoveryResult(queryName, orgJson);
                            } else {
                                resolved = new ResolvedEntity(queryName, ResolutionStatus.NOT_FOUND, new ArrayList<>());
                            }
                            break;
                        case "group":
                            String groupJson = groupDiscoveryService.searchGroups(queryName, 5);
                            resolved = parseDiscoveryResult(queryName, groupJson);
                            break;
                        case "table":
                            String tableJson = tableDiscoveryService.searchTables(queryName, 5);
                            resolved = parseDiscoveryResult(queryName, tableJson);
                            break;
                        case "businessobject":
                            // We do not eagerly resolve business objects into tables.
                            // The planner will decide if this maps to a table if the capability is available.
                            resolved = new ResolvedEntity(queryName, ResolutionStatus.NOT_FOUND, new ArrayList<>());
                            break;
                        default:
                            // Entities we don't actively resolve yet (e.g., capability, application, etc.)
                            resolved = new ResolvedEntity(queryName, ResolutionStatus.NOT_FOUND, new ArrayList<>());
                            break;
                    }
                } catch (Exception e) {
                    // Fail gracefully on individual entities
                    resolved = new ResolvedEntity(queryName, ResolutionStatus.NOT_FOUND, new ArrayList<>());
                }

                if (resolved != null) {
                    resolvedEntities.put(entityType, resolved);
                }
            }
        }

        return new InstanceAwareRequirement(analysis, resolvedEntities);
    }

    private ResolvedEntity parseDiscoveryResult(String query, String jsonResult) throws Exception {
        JsonNode rootNode = objectMapper.readTree(jsonResult);
        JsonNode resultNode = rootNode.path("result");
        
        List<MatchRecord> matches = new ArrayList<>();
        if (resultNode.isArray()) {
            for (JsonNode node : resultNode) {
                MatchRecord match = new MatchRecord();
                
                String sysId = node.path("sys_id").path("value").asText("");
                if (sysId.isBlank()) {
                    sysId = node.path("sys_id").asText(""); // fallback if not an object
                }
                
                String name = node.path("name").path("value").asText("");
                if (name.isBlank()) {
                    name = node.path("name").asText(""); // fallback if not an object
                }
                
                match.setSysId(sysId);
                match.setName(name);
                
                Map<String, Object> fields = new HashMap<>();
                Iterator<Map.Entry<String, JsonNode>> fieldsIter = node.fields();
                while (fieldsIter.hasNext()) {
                    Map.Entry<String, JsonNode> fieldEntry = fieldsIter.next();
                    String key = fieldEntry.getKey();
                    JsonNode valNode = fieldEntry.getValue();
                    String displayVal = valNode.path("display_value").asText(null);
                    if (displayVal == null) {
                        displayVal = valNode.asText(null);
                    }
                    fields.put(key, displayVal);
                }
                
                match.setFields(fields);
                matches.add(match);
            }
        }

        ResolutionStatus status;
        if (matches.isEmpty()) {
            status = ResolutionStatus.NOT_FOUND;
        } else if (matches.size() == 1) {
            status = ResolutionStatus.EXACT_MATCH;
        } else {
            // Check for exact match among multiple
            boolean exactMatchFound = false;
            for (MatchRecord m : matches) {
                if (query.equalsIgnoreCase(m.getName()) || 
                    (m.getFields() != null && query.equalsIgnoreCase((String)m.getFields().get("label")))) {
                    matches.clear();
                    matches.add(m);
                    exactMatchFound = true;
                    break;
                }
            }
            if (exactMatchFound) {
                status = ResolutionStatus.EXACT_MATCH;
            } else {
                status = ResolutionStatus.AMBIGUOUS;
            }
        }

        return new ResolvedEntity(query, status, matches);
    }
}
