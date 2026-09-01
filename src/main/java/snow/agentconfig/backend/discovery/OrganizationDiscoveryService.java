package snow.agentconfig.backend.discovery;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;

@Service
public class OrganizationDiscoveryService {

    private final ServiceNowTableClient tableClient;

    public OrganizationDiscoveryService(ServiceNowTableClient tableClient) {
        this.tableClient = tableClient;
    }

    public String searchOrganizations(String searchTerm, int limit) {
        // We verified customer_account fails with 400 Bad Request, but core_company works
        String query = "nameLIKE" + searchTerm;
        String fields = "sys_id,name,active"; // Using active instead of account_code,primary_contact which might not exist

        return tableClient.searchRecords(
                "core_company",
                query,
                fields,
                limit
        );
    }
}
