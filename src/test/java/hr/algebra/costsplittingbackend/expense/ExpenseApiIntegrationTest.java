package hr.algebra.costsplittingbackend.expense;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.algebra.costsplittingbackend.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;

/** INTEGRACIJSKI test (Dev 3): REST API troškova kroz pravi kontekst i bazu: načini podjele, validacija i pravila stanja. */
class ExpenseApiIntegrationTest extends AbstractApiIntegrationTest {

    private String ana;
    private String ivo;
    private String groupId;

    private void setUpGroup() throws Exception {
        ana = token("ana@example.com", "Ana");
        ivo = token("ivo@example.com", "Ivo");
        groupId = createGroup(ana, "Put");
        addMember(ana, groupId, "ivo@example.com");
    }

    private String expensesUrl() {
        return "/api/groups/" + groupId + "/expenses";
    }

    @Test
    void ratioSplit_isProportionalToWeightsAfterConfirm() throws Exception {
        setUpGroup();
        String id = field(authedPost(ana, expensesUrl(), """
                {"description":"Najam","splitMode":"RATIO","items":[{"name":"Najam","amountCents":4000}],
                 "participants":[{"userId":"%s","value":1},{"userId":"%s","value":3}]}"""
                .formatted(userId("ana@example.com"), userId("ivo@example.com")))
                .andExpect(status().isCreated()).andReturn(), "$.id");

        authedPost(ana, "/api/expenses/" + id + "/confirm", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.shares[0].amountCents").value(1000))
                .andExpect(jsonPath("$.shares[1].amountCents").value(3000));
    }

    @Test
    void listReturnsStoredExpensesWithTheirBillTree() throws Exception {
        setUpGroup();
        createExpense(ana, groupId, "Prvi", 1000);
        createExpense(ivo, groupId, "Drugi", 2000);

        authedGet(ivo, expensesUrl()).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].bill.name").value("Račun"));
    }

    @Test
    void renameWorksOnDraftAndIsRejectedAfterConfirm() throws Exception {
        setUpGroup();
        String id = createExpense(ana, groupId, "Staro", 1000);

        authedPatch(ana, "/api/expenses/" + id, "{\"description\":\"Novo\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.description").value("Novo"));

        authedPost(ana, "/api/expenses/" + id + "/confirm", null).andExpect(status().isOk());
        authedPatch(ana, "/api/expenses/" + id, "{\"description\":\"Opet\"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_EXPENSE_STATE"));
    }

    @Test
    void settleRequiresConfirmedExpense_andSettledExpenseIsFinal() throws Exception {
        setUpGroup();
        String id = createExpense(ana, groupId, "Večera", 1000);

        authedPost(ana, "/api/expenses/" + id + "/settle", null).andExpect(status().isConflict());
        authedPost(ana, "/api/expenses/" + id + "/confirm", null).andExpect(status().isOk());
        authedPost(ana, "/api/expenses/" + id + "/settle", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SETTLED"));
        authedPost(ana, "/api/expenses/" + id + "/settle", null).andExpect(status().isConflict());
        authedPost(ana, "/api/expenses/" + id + "/confirm", null).andExpect(status().isConflict());
    }

    @Test
    void invalidRequestsAreRejectedWithFieldErrors() throws Exception {
        setUpGroup();

        authedPost(ana, expensesUrl(), "{\"description\":\"\",\"splitMode\":\"EQUAL\",\"items\":[]}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        authedPost(ana, expensesUrl(), """
                {"description":"x","splitMode":"EQUAL","items":[{"name":"a","amountCents":0}]}""")
                .andExpect(status().isBadRequest());
        authedPost(ana, expensesUrl(), """
                {"description":"x","splitMode":"EXACT","items":[{"name":"a","amountCents":100}]}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PARTICIPANTS_REQUIRED"));
    }

    @Test
    void participantOutsideTheGroupIsRejected() throws Exception {
        setUpGroup();
        token("tea@example.com", "Tea");

        authedPost(ana, expensesUrl(), """
                {"description":"x","splitMode":"EQUAL","items":[{"name":"a","amountCents":100}],
                 "participants":[{"userId":"%s","value":0}]}""".formatted(userId("tea@example.com")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("NOT_A_MEMBER"));
    }

    @Test
    void outsiderCannotCreateListOrChangeExpenses() throws Exception {
        setUpGroup();
        String tea = token("tea@example.com", "Tea");
        String id = createExpense(ana, groupId, "Večera", 1000);

        authedPost(tea, expensesUrl(), "{\"description\":\"x\",\"splitMode\":\"EQUAL\",\"items\":[{\"name\":\"a\",\"amountCents\":100}]}")
                .andExpect(status().isForbidden());
        authedGet(tea, expensesUrl()).andExpect(status().isForbidden());
        authedPost(tea, "/api/expenses/" + id + "/confirm", null).andExpect(status().isForbidden());
    }

    @Test
    void unknownExpenseIs404() throws Exception {
        setUpGroup();

        authedPost(ana, "/api/expenses/" + java.util.UUID.randomUUID() + "/confirm", null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("EXPENSE_NOT_FOUND"));
    }
}
