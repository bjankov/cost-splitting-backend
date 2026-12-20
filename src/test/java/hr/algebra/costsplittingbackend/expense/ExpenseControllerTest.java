package hr.algebra.costsplittingbackend.expense;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.expense.ExpenseDtos.CreateExpenseRequest;
import hr.algebra.costsplittingbackend.expense.ExpenseDtos.ExpenseResponse;
import hr.algebra.costsplittingbackend.expense.ExpenseDtos.RenameRequest;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

/** UNIT test (Dev 3): ExpenseController. ExpenseService je mock; provjerava se mapiranje Expense -> ExpenseResponse i ID korisnika iz JWT-a. */
class ExpenseControllerTest {

    private final ExpenseService service = mock(ExpenseService.class);
    private final ExpenseController controller = new ExpenseController(service);
    private final UUID userId = UUID.randomUUID();
    private final UUID groupId = UUID.randomUUID();
    private final UUID expenseId = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(userId.toString()).build();

    private Expense expense() {
        return Expense.draft(groupId, userId, "Večera", SplitMode.EQUAL,
                BillCategory.fromItems("Račun", List.of(new BillItem("Pizza", "Hrana", 3000))),
                List.of(ShareInput.equalShare(userId)));
    }

    private final CreateExpenseRequest request = new CreateExpenseRequest("Večera", SplitMode.EQUAL,
            List.of(new CreateExpenseRequest.Item("Pizza", "Hrana", 3000)), null);

    @Test
    void create_returnsResponseWithCompositeTree() {
        when(service.create(userId, groupId, request)).thenReturn(expense());

        ExpenseResponse response = controller.create(jwt, groupId, request);

        assertEquals("Večera", response.description());
        assertEquals(3000, response.totalCents());
        assertEquals(ExpenseStatus.DRAFT, response.status());
        assertEquals("Račun", response.bill().name());
        assertEquals("Hrana", response.bill().children().get(0).name());
        assertTrue(response.bill().children().get(0).children().get(0).leaf());
        assertFalse(response.bill().leaf());
    }

    @Test
    void list_mapsEveryExpense() {
        when(service.list(userId, groupId)).thenReturn(List.of(expense(), expense()));

        assertEquals(2, controller.list(jwt, groupId).size());
    }

    @Test
    void confirmSettleDuplicateRename_delegateAndMap() {
        when(service.confirm(userId, expenseId)).thenReturn(expense());
        when(service.settle(userId, expenseId)).thenReturn(expense());
        when(service.duplicate(userId, expenseId)).thenReturn(expense());
        when(service.rename(userId, expenseId, "Novo")).thenReturn(expense());

        assertNotNull(controller.confirm(jwt, expenseId));
        assertNotNull(controller.settle(jwt, expenseId));
        assertNotNull(controller.duplicate(jwt, expenseId));
        assertNotNull(controller.rename(jwt, expenseId, new RenameRequest("Novo")));
    }
}
