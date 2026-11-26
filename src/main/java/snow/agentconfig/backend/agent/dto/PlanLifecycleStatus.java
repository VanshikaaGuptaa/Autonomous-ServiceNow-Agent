package snow.agentconfig.backend.agent.dto;

public enum PlanLifecycleStatus {
    DRAFT,
    PENDING_APPROVAL,
    APPROVED,
    EXECUTING,
    COMPLETED,
    PARTIALLY_COMPLETED,
    FAILED,
    REJECTED,
    EXPIRED,
    STALE,
    REQUIRES_REPLAN
}
