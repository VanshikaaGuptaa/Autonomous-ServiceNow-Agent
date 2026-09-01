package snow.agentconfig.backend.agent;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.*;
import snow.agentconfig.backend.discovery.CapabilityDiscoveryService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DependencyAnalysisService {

    private final CapabilityDiscoveryService capabilityDiscoveryService;

    public DependencyAnalysisService(CapabilityDiscoveryService capabilityDiscoveryService) {
        this.capabilityDiscoveryService = capabilityDiscoveryService;
    }

    public DependencyAnalysisResult analyzeDependencies(InstanceAwareRequirement awareRequirement) {
        RequirementAnalysis analysis = awareRequirement.getAnalysis();
        Map<String, ResolvedEntity> resolvedEntities = awareRequirement.getResolvedEntities();
        
        DependencyAnalysisResult result = new DependencyAnalysisResult();
        result.setAnalysis(analysis);
        result.setDomain(analysis.getDomain());
        
        List<Dependency> dependencies = new ArrayList<>();
        List<Dependency> existing = new ArrayList<>();
        List<String> blockers = new ArrayList<>();

        // 1. Capability Analysis
        String domain = analysis.getDomain();
        if (domain != null && !domain.isBlank()) {
            InstanceCapabilityInformation capInfo = capabilityDiscoveryService.isCapabilityAvailable(domain);
            
            // Generate a combined evidence string
            StringBuilder evidenceBuilder = new StringBuilder();
            for (CapabilityEvidence ev : capInfo.getEvidence()) {
                if (evidenceBuilder.length() > 0) evidenceBuilder.append(" ");
                evidenceBuilder.append(ev.getMessage());
            }
            
            if (!capInfo.isAvailable()) {
                dependencies.add(new Dependency("CAPABILITY", domain, "MISSING", evidenceBuilder.toString()));
                blockers.add("Required " + domain + " capability is not available in the target instance.");
            } else {
                existing.add(new Dependency("CAPABILITY", domain, "AVAILABLE", evidenceBuilder.toString()));
            }
        }

        // 2. Entity Analysis
        if (resolvedEntities != null) {
            for (Map.Entry<String, ResolvedEntity> entry : resolvedEntities.entrySet()) {
                String entityType = entry.getKey();
                ResolvedEntity resolved = entry.getValue();
                
                String entityName = resolved.getQuery();
                
                if ("businessobject".equalsIgnoreCase(entityType)) {
                    // Do not treat abstract business objects as missing concrete instance entities.
                    continue;
                }
                
                if (resolved.getStatus() == ResolutionStatus.NOT_FOUND) {
                    boolean isRequestedObject = isRequestedEntity(analysis, entityType);

                    if (isRequestedObject) {
                        dependencies.add(new Dependency("ENTITY", entityName, "MISSING_REQUESTED", "The requested " + entityType + " does not exist and will be planned for creation."));
                    } else {
                        dependencies.add(new Dependency("ENTITY", entityName, "MISSING", "The " + entityType + " could not be resolved in the target instance."));
                        blockers.add(entityType.substring(0, 1).toUpperCase() + entityType.substring(1) + " '" + entityName + "' not found.");
                    }
                } else if (resolved.getStatus() == ResolutionStatus.AMBIGUOUS) {
                    dependencies.add(new Dependency("ENTITY", entityName, "AMBIGUOUS", "Multiple records match the requested " + entityType + "."));
                    blockers.add("Multiple records match the requested " + entityType + " '" + entityName + "'.");
                } else if (resolved.getStatus() == ResolutionStatus.EXACT_MATCH) {
                    existing.add(new Dependency("ENTITY", entityName, "AVAILABLE", "The " + entityType + " exists and is unambiguously resolved."));
                } else {
                    dependencies.add(new Dependency("ENTITY", entityName, "UNKNOWN", "The " + entityType + " resolution status is unknown."));
                    blockers.add("Unknown resolution status for " + entityType + " '" + entityName + "'.");
                }
            }
        }

        result.setDependencies(dependencies);
        result.setExisting(existing);
        result.setBlockers(blockers);

        // Determine Overall Status and Executability
        if (!blockers.isEmpty()) {
            boolean hasAmbiguous = dependencies.stream().anyMatch(d -> "AMBIGUOUS".equals(d.getStatus()));
            if (hasAmbiguous) {
                result.setStatus("NEEDS_CLARIFICATION");
            } else {
                result.setStatus("BLOCKED");
            }
            result.setCanExecute(false);
        } else {
            result.setStatus("READY");
            result.setCanExecute(true);
        }

        return result;
    }

    private boolean isRequestedEntity(RequirementAnalysis analysis, String entityType) {
        if (analysis == null || analysis.getIntent() == null) return false;
        String intent = analysis.getIntent().toLowerCase();
        
        // Only CREATE intents have missing "requested objects" that shouldn't be blocked.
        if (!intent.startsWith("create")) {
            return false;
        }

        // If the entity type is explicitly in the intent name (e.g., CREATE_GROUP -> group)
        if (intent.contains(entityType.toLowerCase())) {
            return true;
        }

        // If the entity type is mentioned in the target
        if (analysis.getDesiredOutcome() != null && analysis.getDesiredOutcome().getTarget() != null) {
            String target = analysis.getDesiredOutcome().getTarget().toLowerCase();
            if (target.contains(entityType.toLowerCase()) || entityType.toLowerCase().contains(target)) {
                return true;
            }
        }
        
        return false;
    }
}
