package snow.agentconfig.backend.servicenow;

import java.time.Instant;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class ServiceNowAuthService {

    private final WebClient webClient;
    private final ServiceNowProperties properties;

    private String accessToken;
    private Instant tokenExpiry;

    public ServiceNowAuthService(
            WebClient webClient,
            ServiceNowProperties properties
    ) {
        this.webClient = webClient;
        this.properties = properties;
    }

    public synchronized String getAccessToken() {

        // Reuse the existing token if it is still valid
        if (accessToken != null
                && tokenExpiry != null
                && Instant.now().isBefore(tokenExpiry)) {

            return accessToken;
        }

        OAuthTokenResponse tokenResponse = webClient
                .post()
                .uri(properties.getBaseUrl() + "/oauth_token.do")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue(
                        "grant_type=client_credentials"
                                + "&client_id=" + properties.getClientId()
                                + "&client_secret=" + properties.getClientSecret()
                )
                .retrieve()
                .bodyToMono(OAuthTokenResponse.class)
                .block();

        if (tokenResponse == null || tokenResponse.accessToken() == null) {
            throw new RuntimeException("Failed to obtain ServiceNow access token");
        }

        this.accessToken = tokenResponse.accessToken();

        // Refresh 60 seconds before actual expiry
        long expiresIn = tokenResponse.expiresIn();
        long safeExpiry = Math.max(expiresIn - 60, 1);

        this.tokenExpiry = Instant.now().plusSeconds(safeExpiry);

        return this.accessToken;
    }
}
