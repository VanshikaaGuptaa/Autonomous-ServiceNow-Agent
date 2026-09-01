package snow.agentconfig.backend.discovery;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;

@Service
public class GroupDiscoveryService {

    private final ServiceNowTableClient tableClient;

    public GroupDiscoveryService(ServiceNowTableClient tableClient) {
        this.tableClient = tableClient;
    }

    public String searchGroups(String searchTerm, int limit) {
        String query = "nameLIKE" + searchTerm;
        String fields = "sys_id,name,active,description,manager";

        return tableClient.searchRecords(
                "sys_user_group",
                query,
                fields,
                limit
        );
    }
}
