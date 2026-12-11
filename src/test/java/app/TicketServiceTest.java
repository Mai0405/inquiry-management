package app;

import app.db.Database;
import app.model.Category;
import app.model.Priority;
import app.model.Status;
import app.model.Ticket;
import app.repository.TicketRepository;
import app.service.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketServiceTest {

    @TempDir
    Path tempDir;

    private TicketService service;

    @BeforeEach
    void setUp() throws Exception {
        Database database = Database.fileDatabase(tempDir.resolve("test.db").toString());
        database.initialize();
        service = new TicketService(new TicketRepository(database));
    }

    @Test
    void createAndSearchTicket() throws Exception {
        long id = service.createTicket(
                "PCが起動しない", "電源を入れても画面が表示されません。",
                "サンプル依頼者A", Category.PC, Priority.HIGH, "担当者1",
                LocalDate.now().plusDays(1));

        Ticket ticket = service.getTicket(id);
        assertEquals("PCが起動しない", ticket.title());
        assertEquals(Status.OPEN, ticket.status());

        List<Ticket> results = service.searchTickets("起動", null, Category.PC);
        assertEquals(1, results.size());
        assertEquals(id, results.get(0).id());
    }

    @Test
    void completingTicketSetsResolvedAt() throws Exception {
        long id = service.createTicket(
                "パスワードリセット", "", "サンプル依頼者B",
                Category.ACCOUNT, Priority.MEDIUM, "担当者1", null);

        service.changeStatus(id, Status.DONE);
        Ticket done = service.getTicket(id);
        assertEquals(Status.DONE, done.status());
        assertNotNull(done.resolvedAt());

        service.changeStatus(id, Status.IN_PROGRESS);
        Ticket reopened = service.getTicket(id);
        assertNull(reopened.resolvedAt());
    }

    @Test
    void overdueExcludesDoneTickets() throws Exception {
        long overdueId = service.createTicket(
                "ネットワーク障害", "", "サンプル依頼者C",
                Category.NETWORK, Priority.HIGH, "未割当", LocalDate.now().minusDays(1));
        long doneId = service.createTicket(
                "完了済みの依頼", "", "サンプル依頼者D",
                Category.SOFTWARE, Priority.LOW, "担当者2", LocalDate.now().minusDays(1));
        service.changeStatus(doneId, Status.DONE);

        List<Ticket> overdue = service.listOverdueTickets();
        assertEquals(1, overdue.size());
        assertEquals(overdueId, overdue.get(0).id());
    }

    @Test
    void commentsAndCounts() throws Exception {
        service.seedSampleData();

        assertFalse(service.isEmpty());
        assertTrue(service.countByStatus().containsKey("完了"));
        assertTrue(service.countByCategory().containsKey("PC"));

        long id = service.listTickets().get(0).id();
        service.addComment(id, "担当者1", "対応を開始しました。");
        assertFalse(service.listComments(id).isEmpty());
    }

    @Test
    void blankTitleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.createTicket(
                " ", "", "サンプル依頼者A", Category.PC, Priority.LOW, "担当者1", null));
    }
}
