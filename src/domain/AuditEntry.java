package domain;

import java.time.LocalDateTime;

public final class AuditEntry {
    private final LocalDateTime occurredAt;
    private final String employeeId;
    private final String action;
    private final String entityType;
    private final String recordId;
    private final String details;

    AuditEntry(LocalDateTime occurredAt, String employeeId, String action,
            String entityType, String recordId, String details) {
        this.occurredAt = occurredAt;
        this.employeeId = employeeId;
        this.action = action;
        this.entityType = entityType;
        this.recordId = recordId;
        this.details = details;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public String getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getRecordId() {
        return recordId;
    }

    public String getDetails() {
        return details;
    }
}
