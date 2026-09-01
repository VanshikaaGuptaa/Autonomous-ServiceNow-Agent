package snow.agentconfig.backend.agent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import snow.agentconfig.backend.agent.dto.*;
import snow.agentconfig.backend.discovery.CapabilityDiscoveryService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class DependencyAnalysisServiceTest {

    private CapabilityDiscoveryService capabilityDiscoveryService;
    private DependencyAnalysisService dependencyAnalysisService;

    @BeforeEach
    void setUp() {
        capabilityDiscoveryService = Mockito.mock(CapabilityDiscoveryService.class);
        dependencyAnalysisService = new DependencyAnalysisService(capabilityDiscoveryService);
    }

    private InstanceAwareRequirement createMockRequirement(String domain, Map<String, ResolutionStatus> entityStatuses) {
        RequirementAnalysis analysis = new RequirementAnalysis();
        analysis.setDomain(domain);
        
        Map<String, ResolvedEntity> resolvedEntities = new HashMap<>();
        for (Map.Entry<String, ResolutionStatus> entry : entityStatuses.entrySet()) {
            ResolvedEntity resolved = new ResolvedEntity();
            resolved.setQuery(entry.getKey() + " Query");
            resolved.setStatus(entry.getValue());
            resolvedEntities.put(entry.getKey(), resolved);
        }

        InstanceAwareRequirement req = new InstanceAwareRequirement();
        req.setAnalysis(analysis);
        req.setResolvedEntities(resolvedEntities);
        return req;
    }

    @Test
    void testAllDependenciesAvailable_ReturnsReady() {
        when(capabilityDiscoveryService.isCapabilityAvailable("CSM"))
                .thenReturn(new InstanceCapabilityInformation("CSM", true, List.of(
                        new CapabilityEvidence("TABLE", "sn_customerservice_case", "FOUND", "Table found")
                )));

        InstanceAwareRequirement req = createMockRequirement("CSM", Map.of(
                "user", ResolutionStatus.EXACT_MATCH,
                "organization", ResolutionStatus.EXACT_MATCH
        ));

        DependencyAnalysisResult result = dependencyAnalysisService.analyzeDependencies(req);

        assertEquals("READY", result.getStatus());
        assertTrue(result.isCanExecute());
        assertTrue(result.getBlockers().isEmpty());
        assertEquals(1, result.getExisting().stream().filter(d -> d.getType().equals("CAPABILITY")).count());
        assertEquals(2, result.getExisting().stream().filter(d -> d.getType().equals("ENTITY")).count());
    }

    @Test
    void testCapabilityMissing_ReturnsBlocked() {
        when(capabilityDiscoveryService.isCapabilityAvailable("CSM"))
                .thenReturn(new InstanceCapabilityInformation("CSM", false, List.of(
                        new CapabilityEvidence("TABLE", "sn_customerservice_case", "NOT_FOUND", "Table not found")
                )));

        InstanceAwareRequirement req = createMockRequirement("CSM", Map.of(
                "user", ResolutionStatus.EXACT_MATCH
        ));

        DependencyAnalysisResult result = dependencyAnalysisService.analyzeDependencies(req);

        assertEquals("BLOCKED", result.getStatus());
        assertFalse(result.isCanExecute());
        assertFalse(result.getBlockers().isEmpty());
        assertTrue(result.getBlockers().stream().anyMatch(b -> b.contains("CSM capability is not available")));
    }

    @Test
    void testEntityMissing_ReturnsBlocked() {
        when(capabilityDiscoveryService.isCapabilityAvailable("CSM"))
                .thenReturn(new InstanceCapabilityInformation("CSM", true, List.of()));

        InstanceAwareRequirement req = createMockRequirement("CSM", Map.of(
                "user", ResolutionStatus.EXACT_MATCH,
                "organization", ResolutionStatus.NOT_FOUND
        ));

        DependencyAnalysisResult result = dependencyAnalysisService.analyzeDependencies(req);

        assertEquals("BLOCKED", result.getStatus());
        assertFalse(result.isCanExecute());
        assertTrue(result.getBlockers().stream().anyMatch(b -> b.contains("not found")));
    }

    @Test
    void testEntityAmbiguous_ReturnsAmbiguous() {
        when(capabilityDiscoveryService.isCapabilityAvailable("CSM"))
                .thenReturn(new InstanceCapabilityInformation("CSM", true, List.of()));

        InstanceAwareRequirement req = createMockRequirement("CSM", Map.of(
                "user", ResolutionStatus.AMBIGUOUS
        ));

        DependencyAnalysisResult result = dependencyAnalysisService.analyzeDependencies(req);

        assertEquals("NEEDS_CLARIFICATION", result.getStatus());
        assertFalse(result.isCanExecute());
        assertTrue(result.getBlockers().stream().anyMatch(b -> b.contains("Multiple records match")));
    }

    @Test
    void testCapabilityUnknown_TreatedAsAvailableForMVP() {
        // As per MVP design, unknown domains default to available but log evidence
        when(capabilityDiscoveryService.isCapabilityAvailable("CUSTOM_DOMAIN"))
                .thenReturn(new InstanceCapabilityInformation("CUSTOM_DOMAIN", true, List.of(
                        new CapabilityEvidence("CAPABILITY", "CUSTOM_DOMAIN", "UNKNOWN", "Not implemented")
                )));

        InstanceAwareRequirement req = createMockRequirement("CUSTOM_DOMAIN", Map.of());

        DependencyAnalysisResult result = dependencyAnalysisService.analyzeDependencies(req);

        assertEquals("READY", result.getStatus());
        assertTrue(result.isCanExecute());
    }
}
