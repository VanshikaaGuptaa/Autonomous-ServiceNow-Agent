package snow.agentconfig.backend.agent;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.agent.dto.DocumentationEvidence;

import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentationResearchService {

    public List<DocumentationEvidence> research(String topic, String domain) {
        // In a future phase, this will connect to a vector DB or ServiceNow documentation API
        // For now, this provides deterministic verified evidence for the MVP
        List<DocumentationEvidence> evidence = new ArrayList<>();
        
        if ("CSM".equalsIgnoreCase(domain)) {
            evidence.add(new DocumentationEvidence(
                    "DOCUMENTATION", 
                    "ServiceNow Docs: CSM External Users", 
                    "CSM External Users and Organizations", 
                    "External users must be associated with a customer_account (or company) and require specific roles like sn_customerservice.customer or sn_customerservice.customer_admin to create cases.", 
                    "HIGH"
            ));
        }

        return evidence;
    }
}
