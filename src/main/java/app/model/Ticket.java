package app.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Ticket(
        long id,
        String title,
        String description,
        String requesterName,
        Category category,
        Priority priority,
        Status status,
        String assignee,
        LocalDate dueDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime resolvedAt
) {
    public boolean isOverdue(LocalDate today) {
        return status != Status.DONE && dueDate != null && dueDate.isBefore(today);
    }
}
