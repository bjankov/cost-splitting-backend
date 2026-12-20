package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/*
 * Pristup bazi za troškove (Developer 3). Mapira izmedu tablica (expenses, expense_items,
 * expense_shares) i domenskog objekta {@link Expense}, uključujući pretvorbu ravnih redaka
 * stavki u Composite stablo (BillCategory.fromItems) i status u State objekt (Expense.restore).
 *
 * Zašto ručni SQL (JdbcClient) umjesto Spring Data JDBC agregata: Expense ima enkapsuliran
 * promjenjivi state i nepromjenjive dijelove, a pri potvrdi mijenjamo samo status i udjele.
 * Eksplicitni upiti daju punu kontrolu nad time što se zapisuje.
 *
 * Napomena o skalabilnosti: findByGroup() radi 2 dodatna upita po trošku (N+1). Za veličinu
 * grupe koju ova aplikacija očekuje je prihvatljivo; ako postane usko grlo, rješenje je
 * jedan upit po tablici s "WHERE expense_id IN (...)".
 */
@Repository
public class ExpenseRepository {

    private record Row(UUID id, UUID groupId, UUID payerId, String description,
                       SplitMode mode, ExpenseStatus status, java.time.Instant createdAt) {}

    private static final String SELECT =
            "SELECT id, group_id, payer_id, description, split_mode, status, created_at FROM expenses";

    private final JdbcClient jdbc;

    public ExpenseRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Sprema novi trošak (zaglavlje, stavke, sudionike) i postavlja mu id. */
    public void insert(Expense expense) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO expenses (id, group_id, payer_id, description, split_mode, status)
                        VALUES (:id, :g, :p, :d, :m, :s)""")
                .param("id", id).param("g", expense.groupId()).param("p", expense.payerId())
                .param("d", expense.description()).param("m", expense.splitMode().name())
                .param("s", expense.status().name())
                .update();

        List<BillItem> items = expense.items();
        for (int i = 0; i < items.size(); i++) {
            BillItem item = items.get(i);
            jdbc.sql("""
                            INSERT INTO expense_items (expense_id, position, category, name, amount_cents)
                            VALUES (:e, :pos, :c, :n, :a)""")
                    .param("e", id).param("pos", i).param("c", item.category())
                    .param("n", item.name()).param("a", item.totalCents())
                    .update();
        }

        List<ShareInput> inputs = expense.inputs();
        for (int i = 0; i < inputs.size(); i++) {
            jdbc.sql("""
                            INSERT INTO expense_shares (expense_id, user_id, position, input_value)
                            VALUES (:e, :u, :pos, :v)""")
                    .param("e", id).param("u", inputs.get(i).participantId())
                    .param("pos", i).param("v", inputs.get(i).value())
                    .update();
        }
        expense.assignId(id);
    }

    /** Sprema promjene stanja: opis, status i (ako su izračunati) udjele. */
    public void update(Expense expense) {
        jdbc.sql("UPDATE expenses SET description = :d, status = :s WHERE id = :id")
                .param("d", expense.description()).param("s", expense.status().name())
                .param("id", expense.id()).update();
        for (Share share : expense.shares()) {
            jdbc.sql("UPDATE expense_shares SET amount_cents = :a WHERE expense_id = :e AND user_id = :u")
                    .param("a", share.amountCents()).param("e", expense.id())
                    .param("u", share.participantId()).update();
        }
    }

    public Optional<Expense> findById(UUID id) {
        return jdbc.sql(SELECT + " WHERE id = :id").param("id", id)
                .query((rs, n) -> toRow(rs)).optional().map(this::hydrate);
    }

    public List<Expense> findByGroup(UUID groupId) {
        return jdbc.sql(SELECT + " WHERE group_id = :g ORDER BY created_at DESC, id").param("g", groupId)
                .query((rs, n) -> toRow(rs)).list().stream().map(this::hydrate).toList();
    }

    // ------------------------------------------------------------------ mapiranje

    private static Row toRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Row(rs.getObject("id", UUID.class), rs.getObject("group_id", UUID.class),
                rs.getObject("payer_id", UUID.class), rs.getString("description"),
                SplitMode.valueOf(rs.getString("split_mode")), ExpenseStatus.valueOf(rs.getString("status")),
                rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }

    /** Dohvaća stavke i sudionike i slaže puni domenski objekt. */
    private Expense hydrate(Row row) {
        List<BillItem> items = jdbc.sql("""
                        SELECT category, name, amount_cents FROM expense_items
                         WHERE expense_id = :id ORDER BY position""")
                .param("id", row.id())
                .query((rs, n) -> new BillItem(rs.getString("name"), rs.getString("category"),
                        rs.getLong("amount_cents")))
                .list();

        List<ShareInput> inputs = new ArrayList<>();
        List<Share> shares = new ArrayList<>();
        boolean allCalculated = true;
        List<Object[]> rows = jdbc.sql("""
                        SELECT user_id, input_value, amount_cents FROM expense_shares
                         WHERE expense_id = :id ORDER BY position""")
                .param("id", row.id())
                .query((rs, n) -> new Object[]{rs.getObject("user_id", UUID.class),
                        rs.getLong("input_value"), rs.getObject("amount_cents", Long.class)})
                .list();
        for (Object[] r : rows) {
            UUID userId = (UUID) r[0];
            inputs.add(new ShareInput(userId, (Long) r[1]));
            if (r[2] == null) {
                allCalculated = false;
            } else {
                shares.add(new Share(userId, (Long) r[2]));
            }
        }

        return Expense.restore(row.id(), row.groupId(), row.payerId(), row.description(), row.mode(),
                BillCategory.fromItems("Račun", items), inputs, allCalculated ? shares : List.of(),
                row.status(), row.createdAt());
    }
}
