package app.service;

import app.model.Category;
import app.model.Priority;
import app.model.Status;
import app.model.Ticket;
import app.model.TicketComment;
import app.repository.TicketRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class TicketService {

    private final TicketRepository repository;

    public TicketService(TicketRepository repository) {
        this.repository = repository;
    }

    public long createTicket(String title, String description, String requesterName,
                             Category category, Priority priority, String assignee,
                             LocalDate dueDate) throws SQLException {
        requireText(title, "件名");
        requireText(requesterName, "依頼者");
        if (category == null) {
            throw new IllegalArgumentException("カテゴリを指定してください");
        }
        if (priority == null) {
            throw new IllegalArgumentException("優先度を指定してください");
        }
        String normalizedAssignee = assignee == null || assignee.isBlank() ? "未割当" : assignee.trim();
        return repository.insert(
                title.trim(),
                description == null ? "" : description.trim(),
                requesterName.trim(),
                category,
                priority,
                normalizedAssignee,
                dueDate,
                LocalDateTime.now()
        );
    }

    public List<Ticket> listTickets() throws SQLException {
        return repository.findAll();
    }

    public List<Ticket> searchTickets(String keyword, Status status, Category category) throws SQLException {
        return repository.search(keyword, status, category);
    }

    public Ticket getTicket(long id) throws SQLException {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("問い合わせが見つかりません: ID=" + id));
    }

    public void changeStatus(long id, Status status) throws SQLException {
        if (status == null) {
            throw new IllegalArgumentException("状態を指定してください");
        }
        boolean updated = repository.updateStatus(id, status, LocalDateTime.now());
        if (!updated) {
            throw new IllegalArgumentException("問い合わせが見つかりません: ID=" + id);
        }
    }

    public long addComment(long ticketId, String author, String body) throws SQLException {
        requireText(author, "記入者");
        requireText(body, "対応内容");
        getTicket(ticketId);
        return repository.insertComment(ticketId, author.trim(), body.trim(), LocalDateTime.now());
    }

    public List<TicketComment> listComments(long ticketId) throws SQLException {
        getTicket(ticketId);
        return repository.findComments(ticketId);
    }

    public List<Ticket> listOverdueTickets() throws SQLException {
        return repository.findOverdue(LocalDate.now());
    }

    public Map<String, Long> countByStatus() throws SQLException {
        return repository.countByStatus();
    }

    public Map<String, Long> countByCategory() throws SQLException {
        return repository.countByCategory();
    }

    public boolean isEmpty() throws SQLException {
        return repository.countAll() == 0;
    }

    /** 架空のサンプルデータを登録する。実在の個人・企業情報は含まない。 */
    public void seedSampleData() throws SQLException {
        LocalDate today = LocalDate.now();
        long pc = createTicket("新しいPCのセットアップ依頼", "入社者向けにPCの初期設定と必要なソフトのインストールをお願いします。",
                "サンプル依頼者A", Category.PC, Priority.MEDIUM, "担当者1", today.plusDays(3));
        long account = createTicket("アカウントのパスワードリセット", "ログインできなくなったため、パスワードのリセットをお願いします。",
                "サンプル依頼者B", Category.ACCOUNT, Priority.HIGH, "担当者1", today);
        long network = createTicket("会議室のネットワークがつながらない", "有線LANに接続してもネットワークにつながりません。",
                "サンプル依頼者C", Category.NETWORK, Priority.HIGH, "未割当", today.minusDays(1));
        createTicket("表計算ソフトの操作方法", "集計表の作り方を教えてください。",
                "サンプル依頼者D", Category.SOFTWARE, Priority.LOW, "担当者2", today.plusDays(7));

        changeStatus(pc, Status.IN_PROGRESS);
        addComment(pc, "担当者1", "PCを受け取り、初期設定を開始しました。");
        changeStatus(account, Status.DONE);
        addComment(account, "担当者1", "本人確認のうえ、パスワードをリセットしました。");
        addComment(network, "担当者2", "現地でケーブルとポートを確認予定です。");
    }

    private void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + "を入力してください");
        }
    }
}
