package snow.agentconfig.backend.servicenow;


import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class ServiceNowApiService {

    private final WebClient webClient;
    private final ServiceNowAuthService authService;
    private final ServiceNowProperties properties;

    public ServiceNowApiService(
            WebClient webClient,
            ServiceNowAuthService authService,
            ServiceNowProperties properties
    ) {
        this.webClient = webClient;
        this.authService = authService;
        this.properties = properties;
    }

    public String getUsers() {

        String accessToken = authService.getAccessToken();

        return webClient
                .get()
                .uri(properties.getBaseUrl()
                        + "/api/now/table/sys_user"
                        + "?sysparm_limit=5"
                        + "&sysparm_fields=sys_id,user_name,name,email,active")
                .headers(headers ->
                        headers.setBearerAuth(accessToken))
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }
}
