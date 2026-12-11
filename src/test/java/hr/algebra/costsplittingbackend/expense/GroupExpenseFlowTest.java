package hr.algebra.costsplittingbackend.expense;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Integracijski test cijelog toka, pokreće se uz Testcontainers kao i ostali
 * integracijski testovi. Jedini test koji provjerava SQL nad pravim PostgreSQL-om i spajanje
 * svih modula: grupe -> trošak (Composite/Prototype) -> potvrda (State + Strategy) ->
 * salda (Facade) -> obavijesti (Observer + Abstract Factory).
 */
class GroupExpenseFlowTest extends AbstractIntegrationTest {

    private String token(String email, String name) throws Exception {
        postJson("/api/auth/register", """
                {"email":"%s","password":"Lozinka123","fullName":"%s"}""".formatted(email, name))
            .andExpect(status().isCreated());
        MvcResult login = postJson("/api/auth/login", """
                {"identifier":"%s","password":"Lozinka123"}""".formatted(email)).andReturn();
        return field(login, "$.accessToken");
    }

    private ResultActions authedPost(String token, String url, String body) throws Exception {
        var request = post(url).header("Authorization", "Bearer " + token);
        if (body != null) {
            request = request.contentType(MediaType.APPLICATION_JSON).characterEncoding("UTF-8").content(body);
        }
        return mvc.perform(request);
    }

    private ResultActions authedGet(String token, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    @Test
    void fullFlow_groupExpenseConfirmSettlementNotifications() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String ivo = token("ivo@example.com", "Ivo");
        String tea = token("tea@example.com", "Tea");

        String groupId = field(authedPost(ana, "/api/groups", "{\"name\":\"Put\"}")
                .andExpect(status().isCreated()).andReturn(), "$.id");
        authedPost(ana, "/api/groups/" + groupId + "/members", "{\"email\":\"ivo@example.com\"}")
                .andExpect(status().isNoContent());

        // izvanjski korisnik ne vidi grupu
        authedGet(tea, "/api/groups/" + groupId).andExpect(status().isForbidden());

        // Composite: 2 kategorije, ukupno 40,00 EUR; EQUAL -> svi članovi
        MvcResult created = authedPost(ana, "/api/groups/" + groupId + "/expenses", """
                {"description":"Večera","splitMode":"EQUAL","items":[
                  {"name":"Pizza","category":"Hrana","amountCents":3000},
                  {"name":"Pivo","category":"Piće","amountCents":1000}]}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.totalCents").value(4000))
            .andExpect(jsonPath("$.bill.children.length()").value(2))
            .andReturn();
        String expenseId = field(created, "$.id");

        // State: potvrda računa podjelu (Strategy), druga potvrda je nedopuštena
        authedPost(ana, "/api/expenses/" + expenseId + "/confirm", null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.shares.length()").value(2));
        authedPost(ana, "/api/expenses/" + expenseId + "/confirm", null)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_EXPENSE_STATE"));

        // Facade: Ana je platila 40, svaki udio 20 -> Ivo duguje Ani 20,00
        authedGet(ivo, "/api/groups/" + groupId + "/settlement")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.transfers.length()").value(1))
            .andExpect(jsonPath("$.transfers[0].fromName").value("Ivo"))
            .andExpect(jsonPath("$.transfers[0].toName").value("Ana"))
            .andExpect(jsonPath("$.transfers[0].amountCents").value(2000));

        // Observer + Abstract Factory: Ivo je dobio obavijesti (dodan + potvrđen), Ana ne (akter)
        authedGet(ivo, "/api/notifications").andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
        authedGet(ana, "/api/notifications").andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));

        // Prototype: kopija je nova skica
        authedPost(ana, "/api/expenses/" + expenseId + "/duplicate", null)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.description").value("Večera (kopija)"))
            .andExpect(jsonPath("$.totalCents").value(4000));

        // Podmiri sve -> salda ostaju prazna
        authedPost(ana, "/api/groups/" + groupId + "/settlement/settle-all", null)
            .andExpect(status().isOk()).andExpect(jsonPath("$.settled").value(1));
        authedGet(ana, "/api/groups/" + groupId + "/settlement")
            .andExpect(jsonPath("$.transfers.length()").value(0));
    }

    @Test
    void exactModeWithWrongSum_isRejectedAtDraftCreation() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String groupId = field(authedPost(ana, "/api/groups", "{\"name\":\"G\"}").andReturn(), "$.id");
        String anaId = field(authedGet(ana, "/api/groups/" + groupId).andReturn(), "$.ownerId");

        authedPost(ana, "/api/groups/" + groupId + "/expenses", """
                {"description":"x","splitMode":"EXACT","items":[{"name":"a","amountCents":1000}],
                 "participants":[{"userId":"%s","value":999}]}""".formatted(anaId))
            .andExpect(status().is4xxClientError());
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mvc.perform(get("/api/groups")).andExpect(status().isUnauthorized());
    }
}
