package app.repository;

import app.db.Database;
import app.model.Category;
import app.model.Priority;
import app.model.Status;
import app.model.Ticket;
import app.model.TicketComment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TicketRepository {

    private final Database database;

    public TicketRepository(Database database) {
        this.database = database;
    }

    public long insert(String title, String description, String requesterName,
                       Category category, Priority priority, String assignee,
                       LocalDate dueDate, LocalDateTime now) throws SQLException {
        String sql = """
                INSERT INTO tickets
                    (title, description, requester_name, category, priority, status,
                     assignee, due_date, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, '未対応', ?, ?, ?, ?)
                """;
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setString(3, requesterName);
            statement.setString(4, category.label());
            statement.setString(5, priority.label());
            statement.setString(6, assignee);
            statement.setString(7, dueDate == null ? null : dueDate.toString());
            statement.setString(8, now.toString());
            statement.setString(9, now.toString());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("問い合わせIDを取得できませんでした");
            }
        }
    }

    public List<Ticket> findAll() throws SQLException {
        String sql = """
                SELECT * FROM tickets
                ORDER BY CASE WHEN due_date IS NULL THEN 1 ELSE 0 END, due_date, id
                """;
        return queryTickets(sql, List.of());
    }

    public Optional<Ticket> findById(long id) throws SQLException {
        List<Ticket> tickets = queryTickets("SELECT * FROM tickets WHERE id = ?", List.of(id));
        return tickets.stream().findFirst();
    }

    public List<Ticket> search(String keyword, Status status, Category category) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM tickets WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (title LIKE ? OR description LIKE ? OR requester_name LIKE ?)");
            String pattern = "%" + keyword.trim() + "%";
            parameters.add(pattern);
            parameters.add(pattern);
            parameters.add(pattern);
        }
        if (status != null) {
            sql.append(" AND status = ?");
            parameters.add(status.label());
        }
        if (category != null) {
            sql.append(" AND category = ?");
            parameters.add(category.label());
        }
        sql.append(" ORDER BY CASE WHEN due_date IS NULL THEN 1 ELSE 0 END, due_date, id");
        return queryTickets(sql.toString(), parameters);
    }

    public List<Ticket> findOverdue(LocalDate today) throws SQLException {
        String sql = """
                SELECT * FROM tickets
                WHERE status <> '完了' AND due_date IS NOT NULL AND due_date < ?
                ORDER BY due_date, id
                """;
        return queryTickets(sql, List.of(today.toString()));
    }

    public boolean updateStatus(long id, Status status, LocalDateTime now) throws SQLException {
        String sql = """
                UPDATE tickets
                SET status = ?, updated_at = ?,
                    resolved_at = CASE WHEN ? = '完了' THEN ? ELSE NULL END
                WHERE id = ?
                """;
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.label());
            statement.setString(2, now.toString());
            statement.setString(3, status.label());
            statement.setString(4, now.toString());
            statement.setLong(5, id);
            return statement.executeUpdate() > 0;
        }
    }

    public long insertComment(long ticketId, String author, String body, LocalDateTime now) throws SQLException {
        String sql = """
                INSERT INTO ticket_comments (ticket_id, author, body, created_at)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, ticketId);
            statement.setString(2, author);
            statement.setString(3, body);
            statement.setString(4, now.toString());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("コメントIDを取得できませんでした");
            }
        }
    }

    public List<TicketComment> findComments(long ticketId) throws SQLException {
        String sql = """
                SELECT c.* FROM ticket_comments c
                JOIN tickets t ON t.id = c.ticket_id
                WHERE c.ticket_id = ?
                ORDER BY c.created_at, c.id
                """;
        List<TicketComment> comments = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ticketId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    comments.add(new TicketComment(
                            result.getLong("id"),
                            result.getLong("ticket_id"),
                            result.getString("author"),
                            result.getString("body"),
                            LocalDateTime.parse(result.getString("created_at"))
                    ));
                }
            }
        }
        return comments;
    }

    public Map<String, Long> countByStatus() throws SQLException {
        return countGroupedBy("status");
    }

    public Map<String, Long> countByCategory() throws SQLException {
        return countGroupedBy("category");
    }

    public long countAll() throws SQLException {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM tickets")) {
            return result.next() ? result.getLong(1) : 0;
        }
    }

    private Map<String, Long> countGroupedBy(String column) throws SQLException {
        // column は内部で決めた固定値（status / category）だけを受け取る
        String sql = "SELECT " + column + " AS name, COUNT(*) AS total FROM tickets GROUP BY " + column + " ORDER BY total DESC, name";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                counts.put(result.getString("name"), result.getLong("total"));
            }
        }
        return counts;
    }

    private List<Ticket> queryTickets(String sql, List<Object> parameters) throws SQLException {
        List<Ticket> tickets = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    tickets.add(mapTicket(result));
                }
            }
        }
        return tickets;
    }

    private Ticket mapTicket(ResultSet result) throws SQLException {
        String dueDate = result.getString("due_date");
        String resolvedAt = result.getString("resolved_at");
        return new Ticket(
                result.getLong("id"),
                result.getString("title"),
                result.getString("description"),
                result.getString("requester_name"),
                Category.fromLabel(result.getString("category")),
                Priority.fromLabel(result.getString("priority")),
                Status.fromLabel(result.getString("status")),
                result.getString("assignee"),
                dueDate == null ? null : LocalDate.parse(dueDate),
                LocalDateTime.parse(result.getString("created_at")),
                LocalDateTime.parse(result.getString("updated_at")),
                resolvedAt == null ? null : LocalDateTime.parse(resolvedAt)
        );
    }
}
