package snow.agentconfig.backend.configuration;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import snow.agentconfig.backend.configuration.dto.ConfigurationPreviewRequest;
import snow.agentconfig.backend.configuration.dto.ConfigurationPreviewResponse;

@RestController
@RequestMapping("/api/configuration")
public class ConfigurationController {

    private final ConfigurationPreviewService previewService;

    public ConfigurationController(ConfigurationPreviewService previewService) {
        this.previewService = previewService;
    }

    @PostMapping("/preview")
    public ConfigurationPreviewResponse preview(@RequestBody ConfigurationPreviewRequest request) {
        if (request == null || request.getTable() == null || request.getTable().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Table name must be provided");
        }
        return previewService.preview(request);
    }
}
