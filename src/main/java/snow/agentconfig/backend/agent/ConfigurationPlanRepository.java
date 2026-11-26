package snow.agentconfig.backend.agent;

import org.springframework.stereotype.Repository;
import snow.agentconfig.backend.agent.dto.ConfigurationPlanEntity;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class ConfigurationPlanRepository {
    private final Map<String, ConfigurationPlanEntity> store = new ConcurrentHashMap<>();

    public void save(ConfigurationPlanEntity entity) {
        store.put(entity.getId(), entity);
    }

    public Optional<ConfigurationPlanEntity> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }
}
