package snow.agentconfig.backend;



import snow.agentconfig.backend.servicenow.ServiceNowProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ServiceNowProperties.class)
public class AutonomousServiceNowEngineerApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                AutonomousServiceNowEngineerApplication.class,
                args
        );
    }
}
