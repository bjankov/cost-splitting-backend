package hr.algebra.costsplittingbackend.notification;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.algebra.costsplittingbackend.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * INTEGRACIJSKI test (Dev 4): cijeli put obavijesti kroz pravu aplikaciju. Akcija jednog korisnika (Observer)
 * stvara obavijest u bazi (Abstract Factory, kanal IN_APP) koju drugi korisnik čita i označava pročitanom.
 */
class NotificationApiIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void expenseCreatedByOneMember_notifiesTheOtherAndOnlyHimCanMarkItRead() throws Exception {
        String ana = token("ana@example.com", "Ana Anić");
        String ivo = token("ivo@example.com", "Ivo");
        String groupId = createGroup(ana, "Put");
        addMember(ana, groupId, "ivo@example.com");

        createExpense(ana, groupId, "Večera", 4050);

        String body = authedGet(ivo, "/api/notifications").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].message").value("Ana Anić je dodao/la trošak „Večera” (40,50 EUR)."))
                .andExpect(jsonPath("$[0].read").value(false))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        String id = com.jayway.jsonpath.JsonPath.read(body, "$[0].id");

        authedPost(ana, "/api/notifications/" + id + "/read", null).andExpect(status().isNotFound());   // tuđa obavijest
        authedPost(ivo, "/api/notifications/" + id + "/read", null).andExpect(status().isNoContent());
        authedGet(ivo, "/api/notifications").andExpect(jsonPath("$[0].read").value(true));
        authedGet(ana, "/api/notifications").andExpect(jsonPath("$.length()").value(0));                // akter je ne dobiva
    }

    @Test
    void markingUnknownNotificationIs404WithCode() throws Exception {
        String ana = token("ana@example.com", "Ana");

        authedPost(ana, "/api/notifications/" + java.util.UUID.randomUUID() + "/read", null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOTIFICATION_NOT_FOUND"));
    }

    @Test
    void notificationsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }
}
