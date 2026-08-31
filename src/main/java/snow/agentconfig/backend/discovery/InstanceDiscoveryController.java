package snow.agentconfig.backend.discovery;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/discovery")
public class InstanceDiscoveryController {

    private final UserDiscoveryService userDiscoveryService;
    private final TableDiscoveryService tableDiscoveryService;
    private final FieldDiscoveryService fieldDiscoveryService;
    private final ReferenceDiscoveryService referenceDiscoveryService;

    public InstanceDiscoveryController(
            UserDiscoveryService userDiscoveryService,
            TableDiscoveryService tableDiscoveryService,
            FieldDiscoveryService fieldDiscoveryService,
            ReferenceDiscoveryService referenceDiscoveryService) {
        this.userDiscoveryService = userDiscoveryService;
        this.tableDiscoveryService = tableDiscoveryService;
        this.fieldDiscoveryService = fieldDiscoveryService;
        this.referenceDiscoveryService = referenceDiscoveryService;
    }

    // ----- User discovery -----
    @GetMapping("/users")
    public String searchUsers(@RequestParam String q, @RequestParam(defaultValue = "10") int limit) {
        return userDiscoveryService.searchUsers(q, limit);
    }

    @GetMapping("/users/{sysId}")
    public String getUser(@PathVariable String sysId) {
        return userDiscoveryService.getUser(sysId);
    }

    // ----- Table discovery -----
    @GetMapping("/tables")
    public String searchTables(@RequestParam(required = false) String q, @RequestParam(defaultValue = "20") int limit) {
        return tableDiscoveryService.searchTables(q, limit);
    }

    @GetMapping("/tables/{tableName}")
    public String getTable(@PathVariable String tableName) {
        return tableDiscoveryService.getTable(tableName);
    }

    // ----- Field discovery -----
    @GetMapping("/tables/{tableName}/fields")
    public String searchFields(@PathVariable String tableName, @RequestParam(required = false) String q, @RequestParam(defaultValue = "20") int limit) {
        return fieldDiscoveryService.searchFields(tableName, q, limit);
    }

    @GetMapping("/tables/{tableName}/fields/{fieldName}")
    public String getField(@PathVariable String tableName, @PathVariable String fieldName) {
        return fieldDiscoveryService.getField(tableName, fieldName);
    }

    // ----- Reference discovery -----
    @GetMapping("/tables/{tableName}/fields/{fieldName}/reference")
    public String getReferenceInfo(@PathVariable String tableName, @PathVariable String fieldName) {
        return referenceDiscoveryService.getReferenceInfo(tableName, fieldName);
    }

    @GetMapping("/tables/{tableName}/fields/{fieldName}/reference/fields")
    public String getReferenceFields(@PathVariable String tableName, @PathVariable String fieldName,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "20") int limit) {
        return referenceDiscoveryService.getReferenceFields(tableName, fieldName, q, limit);
    }

    @GetMapping("/tables/{tableName}/fields/{fieldName}/reference/fields/{referenceField}")
    public String getReferenceField(@PathVariable String tableName, @PathVariable String fieldName,
                                    @PathVariable String referenceField) {
        return referenceDiscoveryService.getReferenceField(tableName, fieldName, referenceField);
    }
}