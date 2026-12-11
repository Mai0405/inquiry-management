package app.model;

import java.time.LocalDateTime;

public record TicketComment(
        long id,
        long ticketId,
        String author,
        String body,
        LocalDateTime createdAt
) {
}
