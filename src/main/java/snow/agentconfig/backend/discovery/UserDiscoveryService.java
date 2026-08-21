package snow.agentconfig.backend.discovery;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;

@Service
public class UserDiscoveryService {

    private final ServiceNowTableClient tableClient;

    public UserDiscoveryService(
            ServiceNowTableClient tableClient
    ) {
        this.tableClient = tableClient;
    }

    public String searchUsers(
            String searchTerm,
            int limit
    ) {

        String query =
                "nameLIKE" + searchTerm
                        + "^ORuser_nameLIKE" + searchTerm
                        + "^ORemailLIKE" + searchTerm;

        String fields =
                "sys_id,name,user_name,email,active";

        return tableClient.searchRecords(
                "sys_user",
                query,
                fields,
                limit
        );
    }

    public String getUser(
            String sysId
    ) {

        String fields =
                "sys_id,name,user_name,email,active";

        return tableClient.getRecord(
                "sys_user",
                sysId,
                fields
        );
    }
}