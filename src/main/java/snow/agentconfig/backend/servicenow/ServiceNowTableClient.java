package snow.agentconfig.backend.servicenow;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class ServiceNowTableClient {

    private final WebClient webClient;
    private final ServiceNowAuthService authService;
    private final ServiceNowProperties properties;

    public ServiceNowTableClient(
            WebClient webClient,
            ServiceNowAuthService authService,
            ServiceNowProperties properties
    ) {
        this.webClient = webClient;
        this.authService = authService;
        this.properties = properties;
    }

    public String searchRecords(
        String table,
        String query,
        String fields,
        int limit
) {

    String accessToken = authService.getAccessToken();

    return webClient
            .get()
            .uri(properties.getBaseUrl()
                    + "/api/now/table/"
                    + table
                    + "?sysparm_limit={limit}"
                    + "&sysparm_display_value=true"
                    + "&sysparm_query={query}"
                    + "&sysparm_fields={fields}",
                    limit,
                    query,
                    fields)
            .headers(headers ->
                    headers.setBearerAuth(accessToken)
            )
            .retrieve()
            .bodyToMono(String.class)
            .block();
}

    public String getRecord(
            String table,
            String sysId,
            String fields
    ) {

        String accessToken = authService.getAccessToken();

        String url = UriComponentsBuilder
                .fromUriString(
                        properties.getBaseUrl()
                                + "/api/now/table/"
                                + table
                                + "/"
                                + sysId
                )
                .queryParam("sysparm_display_value", "true")
                .queryParamIfPresent(
                        "sysparm_fields",
                        fields != null && !fields.isBlank()
                                ? java.util.Optional.of(fields)
                                : java.util.Optional.empty()
                )
                .toUriString();

        return webClient
                .get()
                .uri(url)
                .headers(headers ->
                        headers.setBearerAuth(accessToken)
                )
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }

    public String createRecord(String table, String requestBody) {
        String accessToken = authService.getAccessToken();

        String url = properties.getBaseUrl() + "/api/now/table/" + table;

        return webClient
                .post()
                .uri(url)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }

    public String updateRecord(String table, String sysId, String requestBody) {
        String accessToken = authService.getAccessToken();

        String url = properties.getBaseUrl() + "/api/now/table/" + table + "/" + sysId;

        return webClient
                .put()
                .uri(url)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }
}