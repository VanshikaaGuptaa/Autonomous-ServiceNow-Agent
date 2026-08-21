package snow.agentconfig.backend.discovery;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/discovery")
public class InstanceDiscoveryController {

    private final UserDiscoveryService userDiscoveryService;

    public InstanceDiscoveryController(
            UserDiscoveryService userDiscoveryService
    ) {
        this.userDiscoveryService =
                userDiscoveryService;
    }

    @GetMapping("/users")
    public String searchUsers(

            @RequestParam
            String q,

            @RequestParam(
                    defaultValue = "10"
            )
            int limit
    ) {

        return userDiscoveryService.searchUsers(
                q,
                limit
        );
    }

    @GetMapping("/users/{sysId}")
    public String getUser(
            @PathVariable String sysId
    ) {

        return userDiscoveryService.getUser(
                sysId
        );
    }
}