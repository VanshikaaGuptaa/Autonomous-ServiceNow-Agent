package snow.agentconfig.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import snow.agentconfig.backend.agent.GeminiRequirementAnalyzer;

public class TestAnalyzer {
    public static void main(String[] args) {
        String apiKey = System.getenv("GEMINI_API_KEY");
        WebClient wc = WebClient.builder().build();
        ObjectMapper om = new ObjectMapper();
        GeminiRequirementAnalyzer analyzer = new GeminiRequirementAnalyzer(wc, om, apiKey);
        
        try {
            System.out.println("Calling Gemini...");
            Object res = analyzer.analyze("Create an assignment group for network incidents.");
            System.out.println(om.writeValueAsString(res));
        } catch (Exception e) {
            if (e.getCause() instanceof WebClientResponseException) {
                System.out.println("BODY: " + ((WebClientResponseException) e.getCause()).getResponseBodyAsString());
            } else if (e instanceof WebClientResponseException) {
                System.out.println("BODY: " + ((WebClientResponseException) e).getResponseBodyAsString());
            } else {
                e.printStackTrace();
            }
        }
    }
}
