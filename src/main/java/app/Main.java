package app;

import app.db.Database;
import app.model.Category;
import app.model.Priority;
import app.model.Status;
import app.model.Ticket;
import app.model.TicketComment;
import app.repository.TicketRepository;
import app.service.TicketService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public final class Main {

public static void main(String[] args) throws Exception {
String dbPath = args.length > 1? args[1]: "inquiry.db";
Database database = Database.fileDatabase(dbPath);
database.initialize();
TicketService service = new TicketService(new TicketRepository(database));

if (args.length > 0 && args[0].equals("demo")) {
runDemo(service);
return;
}
runInteractive(service);
}

private static void runDemo(TicketService service) throws Exception {
if (service.isEmpty()) {
service.seedSampleData();
System.out.println("サンプルデータを登録しました。");
}
printTickets("問い合わせ一覧（期限順）", service.listTickets());
printTickets("期限切れの未完了問い合わせ", service.listOverdueTickets());
printCounts("状態別の件数", service.countByStatus());
printCounts("カテゴリ別の件数", service.countByCategory());
}

private static void runInteractive(TicketService service) throws Exception {
try (Scanner scanner = new Scanner(System.in)) {
while (true) {
System.out.println("""

=== 問い合わせ管理ツール ===
1. 一覧表示
2. 新規登録
3. キーワード検索
4. 状態変更
5. 対応コメント追加
6. 詳細と対応履歴表示
7. 期限切れ表示
8. 集計表示
9. サンプルデータ登録
0. 終了
""");
System.out.print("番号を選んでください: ");
String choice = scanner.nextLine().trim();
try {
switch (choice) {
case "1" -> printTickets("問い合わせ一覧（期限順）", service.listTickets());
case "2" -> createTicket(scanner, service);
case "3" -> {
System.out.print("検索キーワード: ");
String keyword = scanner.nextLine();
printTickets("検索結果", service.searchTickets(keyword, null, null));
}
case "4" -> changeStatus(scanner, service);
case "5" -> addComment(scanner, service);
case "6" -> showDetail(scanner, service);
case "7" -> printTickets("期限切れの未完了問い合わせ", service.listOverdueTickets());
case "8" -> {
printCounts("状態別の件数", service.countByStatus());
printCounts("カテゴリ別の件数", service.countByCategory());
}
case "9" -> {
if (service.isEmpty()) {
service.seedSampleData();
System.out.println("サンプルデータを登録しました。");
} else {
System.out.println("すでにデータがあるため、サンプルデータは登録しませんでした。");
}
}
case "0" -> {
System.out.println("終了します。");
return;
}
default -> System.out.println("0〜9の番号を入力してください。");
}
} catch (IllegalArgumentException e) {
System.out.println("入力エラー: " + e.getMessage());
}
}
}
}

private static void createTicket(Scanner scanner, TicketService service) throws Exception {
System.out.print("件名: ");
String title = scanner.nextLine();
System.out.print("内容: ");
String description = scanner.nextLine();
System.out.print("依頼者: ");
String requester = scanner.nextLine();
System.out.print("カテゴリ（PC / アカウント / ネットワーク / ソフトウェア / その他）: ");
Category category = Category.fromLabel(scanner.nextLine().trim());
System.out.print("優先度（高 / 中 / 低）: ");
Priority priority = Priority.fromLabel(scanner.nextLine().trim());
System.out.print("担当者（空欄なら未割当）: ");
String assignee = scanner.nextLine();
System.out.print("期限 YYYY-MM-DD（空欄可）: ");
String due = scanner.nextLine().trim();
LocalDate dueDate = due.isEmpty()? null: LocalDate.parse(due);
long id = service.createTicket(title, description, requester, category, priority, assignee, dueDate);
System.out.println("登録しました。ID=" + id);
}

private static void changeStatus(Scanner scanner, TicketService service) throws Exception {
System.out.print("問い合わせID: ");
long id = Long.parseLong(scanner.nextLine().trim());
System.out.print("新しい状態（未対応 / 対応中 / 保留 / 完了）: ");
Status status = Status.fromLabel(scanner.nextLine().trim());
service.changeStatus(id, status);
System.out.println("状態を変更しました。");
}

private static void addComment(Scanner scanner, TicketService service) throws Exception {
System.out.print("問い合わせID: ");
long id = Long.parseLong(scanner.nextLine().trim());
System.out.print("記入者: ");
String author = scanner.nextLine();
System.out.print("対応内容: ");
String body = scanner.nextLine();
service.addComment(id, author, body);
System.out.println("コメントを追加しました。");
}

private static void showDetail(Scanner scanner, TicketService service) throws Exception {
System.out.print("問い合わせID: ");
long id = Long.parseLong(scanner.nextLine().trim());
Ticket ticket = service.getTicket(id);
printTickets("詳細", List.of(ticket));
System.out.println("内容: " + ticket.description());
List<TicketComment> comments = service.listComments(id);
if (comments.isEmpty()) {
System.out.println("対応履歴はまだありません。");
} else {
System.out.println("--- 対応履歴 ---");
for (TicketComment comment: comments) {
System.out.printf("[%s] %s: %s%n", comment.createdAt(), comment.author(), comment.body());
}
}
}

private static void printTickets(String heading, List<Ticket> tickets) {
System.out.println("\n--- " + heading + " ---");
if (tickets.isEmpty()) {
System.out.println("該当する問い合わせはありません。");
return;
}
for (Ticket ticket: tickets) {
String overdue = ticket.isOverdue(LocalDate.now())? " ": "";
System.out.printf("ID=%d [%s] [%s/%s] %s（依頼者: %s / 担当: %s / 期限: %s）%s%n",
ticket.id(), ticket.status().label(), ticket.category().label(),
ticket.priority().label(), ticket.title(), ticket.requesterName(),
ticket.assignee(), ticket.dueDate() == null? "なし": ticket.dueDate(), overdue);
}
}

private static void printCounts(String heading, Map<String, Long> counts) {
System.out.println("\n--- " + heading + " ---");
if (counts.isEmpty()) {
System.out.println("データがありません。");
return;
}
counts.forEach((name, total) -> System.out.printf("%s: %d件%n", name, total));
}
}
