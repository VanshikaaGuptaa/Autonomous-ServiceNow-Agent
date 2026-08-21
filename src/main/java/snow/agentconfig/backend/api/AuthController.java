package snow.agentconfig.backend.api;

import snow.agentconfig.backend.servicenow.ServiceNowApiService;
import snow.agentconfig.backend.servicenow.ServiceNowAuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import java.util.Map;

@RestController
@RequestMapping("/api/debug")
public class AuthController {

    private final ServiceNowAuthService authService;
    private final ServiceNowApiService serviceNowApiService;

    public AuthController(
        ServiceNowAuthService authService,
        ServiceNowApiService serviceNowApiService
) {
    this.authService = authService;
    this.serviceNowApiService = serviceNowApiService;
}
@GetMapping("/users")
public ResponseEntity<String> getUsers() {

    String users = serviceNowApiService.getUsers();

    return ResponseEntity.ok(users);
}
    @GetMapping("/token")
    public ResponseEntity<Map<String, Object>> testToken() {

        authService.getAccessToken();

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "ServiceNow OAuth token obtained successfully"
                )
        );
    }
}
