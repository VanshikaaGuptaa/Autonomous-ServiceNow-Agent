package snow.agentconfig.backend.configuration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import snow.agentconfig.backend.configuration.dto.*;
import snow.agentconfig.backend.discovery.ReferenceDiscoveryService;
import snow.agentconfig.backend.discovery.TableDiscoveryService;
import snow.agentconfig.backend.discovery.FieldDiscoveryService;

import java.util.ArrayList;
import java.util.List;

@Service
public class ConfigurationPreviewService {

    private final TableDiscoveryService tableDiscoveryService;
    private final FieldDiscoveryService fieldDiscoveryService;
    private final ReferenceDiscoveryService referenceDiscoveryService;
    private final ObjectMapper objectMapper;

    public ConfigurationPreviewService(TableDiscoveryService tableDiscoveryService,
                                      FieldDiscoveryService fieldDiscoveryService,
                                      ReferenceDiscoveryService referenceDiscoveryService,
                                      ObjectMapper objectMapper) {
        this.tableDiscoveryService = tableDiscoveryService;
        this.fieldDiscoveryService = fieldDiscoveryService;
        this.referenceDiscoveryService = referenceDiscoveryService;
        this.objectMapper = objectMapper;
    }

    public ConfigurationPreviewResponse preview(ConfigurationPreviewRequest request) {
        ConfigurationPreviewResponse response = new ConfigurationPreviewResponse();
        List<String> errors = new ArrayList<>();
        response.setErrors(errors);
        List<ResolvedField> resolvedFields = new ArrayList<>();
        response.setFields(resolvedFields);
        response.setValid(true);

        // 1. Validate table exists and retrieve metadata
        String tableJson = tableDiscoveryService.getTable(request.getTable());
        JsonNode tableRoot;
        try {
            tableRoot = objectMapper.readTree(tableJson);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to parse table information", e);
        }
        JsonNode tableResult = tableRoot.path("result");
        if (tableResult.isMissingNode() || tableResult.isNull() || (tableResult.isArray() && tableResult.size() == 0) || (tableResult.isObject() && tableResult.isEmpty())) {
            errors.add("Table `" + request.getTable() + "` not found");
            response.setValid(false);
            return response; // Short-circuit validation if root table is invalid
        } else {
            JsonNode tableNode = tableResult.isArray() ? tableResult.get(0) : tableResult;
            ResolvedTable rt = new ResolvedTable();
            rt.setName(tableNode.path("name").asText());
            rt.setLabel(tableNode.path("label").asText());
            response.setTable(rt);
        }

        boolean allFieldsValid = true;

        // 2. Process each field request
        if (request.getFields() != null) {
            for (ConfigurationPreviewRequest.FieldRequest fr : request.getFields()) {
                ResolvedField rf = new ResolvedField();
                rf.setField(fr.getField());
                boolean fieldValid = true;
                List<String> fieldErrors = new ArrayList<>();
                // Get field definition (includes inheritance handling)
                String fieldJson = fieldDiscoveryService.getField(request.getTable(), fr.getField());
                JsonNode fieldRoot;
                try { fieldRoot = objectMapper.readTree(fieldJson); } catch (Exception e) { fieldRoot = null; }
                JsonNode fieldResult = fieldRoot != null ? fieldRoot.path("result") : null;
                if (fieldResult == null || !fieldResult.isArray() || fieldResult.size() == 0) {
                    fieldErrors.add("Field `" + fr.getField() + "` not found on table `" + request.getTable() + "`");
                    fieldValid = false;
                } else {
                    JsonNode fieldNode = fieldResult.get(0);
                    rf.setLabel(fieldNode.path("column_label").asText());
                    
                    // Determine the field type directly from metadata
                    JsonNode typeNode = fieldNode.path("internal_type");
                    String internalType = "";
                    
                    if (typeNode.isObject()) {
                        String link = typeNode.path("link").asText();
                        if (link != null && link.contains("?name=")) {
                            internalType = link.substring(link.indexOf("?name=") + 6);
                        } else {
                            String disp = typeNode.path("display_value").asText();
                            if (disp != null) {
                                internalType = disp.toLowerCase();
                            }
                        }
                    } else {
                        internalType = typeNode.asText();
                    }
                    
                    if (internalType == null || internalType.isEmpty()) {
                        internalType = "unknown";
                    }
                    rf.setType(internalType);
                    rf.setDefinedOn(fieldNode.path("defined_on").asText());
                    
                    // Reference handling based on internal type
                    boolean isReference = "reference".equalsIgnoreCase(internalType);
                    
                    if (fr.getReference() != null) {
                        if (!isReference) {
                            String msg = "Field `" + fr.getField() + "` on table `" + request.getTable() + "` is not a Reference field";
                            fieldErrors.add(msg);
                            fieldValid = false;
                        } else {
                            // Resolve reference info
                            try {
                                String refInfoJson = referenceDiscoveryService.getReferenceInfo(request.getTable(), fr.getField());
                                JsonNode refInfoRoot = objectMapper.readTree(refInfoJson);
                                JsonNode refInfoResult = refInfoRoot != null ? refInfoRoot.path("reference") : null;
                                ResolvedReference resolvedRef = new ResolvedReference();
                                if (refInfoResult != null && !refInfoResult.isMissingNode()) {
                                    resolvedRef.setTable(refInfoResult.path("table").asText());
                                    resolvedRef.setLabel(refInfoResult.path("label").asText());
                                }
                                
                                // Resolve target field if reference config provided
                                String targetFieldName = fr.getReference().getTargetField();
                                if (targetFieldName != null) {
                                    String targetFieldJson = referenceDiscoveryService.getReferenceField(request.getTable(), fr.getField(), targetFieldName);
                                    JsonNode targetRoot = objectMapper.readTree(targetFieldJson);
                                    JsonNode targetResult = targetRoot != null ? targetRoot.path("result") : null;
                                    ResolvedTargetField rtf = new ResolvedTargetField();
                                    
                                    if (targetResult != null && targetResult.isArray() && targetResult.size() > 0) {
                                        JsonNode tfNode = targetResult.get(0);
                                        rtf.setName(tfNode.path("element").asText());
                                        rtf.setLabel(tfNode.path("column_label").asText());
                                        rtf.setValid(true);
                                    } else {
                                        rtf.setName(targetFieldName);
                                        rtf.setValid(false);
                                        String errMsg = "Target field `" + targetFieldName + "` not found on referenced table `" + resolvedRef.getTable() + "`";
                                        fieldErrors.add(errMsg);
                                        fieldValid = false;
                                    }
                                    resolvedRef.setTargetField(rtf);
                                }
                                rf.setReference(resolvedRef);
                            } catch (org.springframework.web.server.ResponseStatusException e) {
                                // Catch validation exception from getReferenceInfo
                                String msg = "Field `" + fr.getField() + "` on table `" + request.getTable() + "` is not a Reference field";
                                fieldErrors.add(msg);
                                fieldValid = false;
                            } catch (Exception e) {
                                fieldErrors.add("Failed to resolve reference info: " + e.getMessage());
                                fieldValid = false;
                            }
                        }
                    }
                }
                rf.setValid(fieldValid);
                rf.setErrors(fieldErrors);
                resolvedFields.add(rf);
                
                if (!fieldValid) {
                    allFieldsValid = false;
                }
            }
        }
        
        // overall validity
        if (!errors.isEmpty() || !allFieldsValid) {
            response.setValid(false);
        }
        
        return response;
    }
}
