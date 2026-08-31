package snow.agentconfig.backend.discovery;

import org.springframework.stereotype.Service;
import snow.agentconfig.backend.servicenow.ServiceNowTableClient;

/**
 * Service for discovering ServiceNow tables (sys_db_object).
 * Reuses ServiceNowTableClient to perform the actual API calls.
 */
@Service
public class TableDiscoveryService {

    private final ServiceNowTableClient tableClient;

    public TableDiscoveryService(ServiceNowTableClient tableClient) {
        this.tableClient = tableClient;
    }

    /**
     * Search tables with optional query and limit.
     *
     * @param q     optional search term; matches against name or label via ServiceNow query syntax
     * @param limit maximum number of results (default 20)
     * @return raw JSON response as String
     */
    public String searchTables(String q, int limit) {
        String query = null;
        if (q != null && !q.isBlank()) {
            query = "nameLIKE" + q + "^ORlabelLIKE" + q;
        }
        String fields = "sys_id,name,label,super_class,extensible";
        return tableClient.searchRecords("sys_db_object", query, fields, limit);
    }

    /**
     * Retrieve a single table definition by its technical name.
     *
     * @param tableName technical table name (e.g., "incident")
     * @return raw JSON response as String (single record)
     */
    public String getTable(String tableName) {
        String query = "name=" + tableName;
        String fields = "sys_id,name,label,super_class,extensible";
        // limit to 1 record
        return tableClient.searchRecords("sys_db_object", query, fields, 1);
    }
}
