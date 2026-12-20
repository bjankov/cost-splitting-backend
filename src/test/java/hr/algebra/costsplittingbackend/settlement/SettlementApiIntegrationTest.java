package hr.algebra.costsplittingbackend.settlement;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.algebra.costsplittingbackend.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;

/** INTEGRACIJSKI test (Dev 4): salda grupe kroz pravi kontekst i bazu (Facade + BalanceCalculator + DebtSimplifier). */
class SettlementApiIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void threeMembersTwoPayers_balancesAndMinimalTransfersAreCorrect() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String ivo = token("ivo@example.com", "Ivo");
        String tea = token("tea@example.com", "Tea");
        String groupId = createGroup(ana, "Put");
        addMember(ana, groupId, "ivo@example.com");
        addMember(ana, groupId, "tea@example.com");

        // Ana plaća 90,00 (30 svatko), Ivo plaća 30,00 (10 svatko)
        authedPost(ana, "/api/expenses/" + createExpense(ana, groupId, "Smještaj", 9000) + "/confirm", null).andExpect(status().isOk());
        authedPost(ivo, "/api/expenses/" + createExpense(ivo, groupId, "Gorivo", 3000) + "/confirm", null).andExpect(status().isOk());

        // saldo: Ana +9000-3000-1000 = +5000, Ivo +3000-3000-1000 = -1000, Tea -3000-1000 = -4000
        authedGet(tea, "/api/groups/" + groupId + "/settlement").andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedTotalCents").value(12000))
                .andExpect(jsonPath("$.balances.length()").value(3))
                .andExpect(jsonPath("$.transfers.length()").value(2))
                .andExpect(jsonPath("$.transfers[0].fromName").value("Tea"))
                .andExpect(jsonPath("$.transfers[0].toName").value("Ana"))
                .andExpect(jsonPath("$.transfers[0].amountCents").value(4000))
                .andExpect(jsonPath("$.transfers[1].fromName").value("Ivo"))
                .andExpect(jsonPath("$.transfers[1].amountCents").value(1000));
    }

    @Test
    void draftExpensesDoNotAffectBalances_andSettleAllClearsConfirmedOnes() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String ivo = token("ivo@example.com", "Ivo");
        String groupId = createGroup(ana, "Put");
        addMember(ana, groupId, "ivo@example.com");
        createExpense(ana, groupId, "Skica", 5000);                                   // ostaje skica
        String confirmed = createExpense(ana, groupId, "Večera", 4000);
        authedPost(ana, "/api/expenses/" + confirmed + "/confirm", null).andExpect(status().isOk());

        authedGet(ivo, "/api/groups/" + groupId + "/settlement")
                .andExpect(jsonPath("$.confirmedTotalCents").value(4000))
                .andExpect(jsonPath("$.transfers[0].amountCents").value(2000));

        authedPost(ivo, "/api/groups/" + groupId + "/settlement/settle-all", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.settled").value(1));
        authedGet(ivo, "/api/groups/" + groupId + "/settlement")
                .andExpect(jsonPath("$.confirmedTotalCents").value(0))
                .andExpect(jsonPath("$.transfers.length()").value(0));
    }

    @Test
    void outsiderCannotReadOrSettle() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String tea = token("tea@example.com", "Tea");
        String groupId = createGroup(ana, "Put");

        authedGet(tea, "/api/groups/" + groupId + "/settlement").andExpect(status().isForbidden());
        authedPost(tea, "/api/groups/" + groupId + "/settlement/settle-all", null).andExpect(status().isForbidden());
    }
}
