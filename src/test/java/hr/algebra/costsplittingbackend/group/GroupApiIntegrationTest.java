package hr.algebra.costsplittingbackend.group;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.algebra.costsplittingbackend.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;

/** INTEGRACIJSKI test (Dev 3): REST API grupa kroz pravi kontekst, sigurnost i bazu. */
class GroupApiIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void createGroup_thenListAndDetailsShowOwnerAsMember() throws Exception {
        String ana = token("ana@example.com", "Ana Anić");

        String id = createGroup(ana, "Put na more");

        authedGet(ana, "/api/groups").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Put na more"));
        authedGet(ana, "/api/groups/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(userId("ana@example.com")))
                .andExpect(jsonPath("$.members.length()").value(1))
                .andExpect(jsonPath("$.members[0].fullName").value("Ana Anić"));
    }

    @Test
    void groupNameIsValidated() throws Exception {
        String ana = token("ana@example.com", "Ana");

        authedPost(ana, "/api/groups", "{\"name\":\"  \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void ownerAddsMember_andMemberThenSeesGroup() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String ivo = token("ivo@example.com", "Ivo");
        String id = createGroup(ana, "Put");

        addMember(ana, id, "IVO@example.com");

        authedGet(ivo, "/api/groups").andExpect(jsonPath("$.length()").value(1));
        authedGet(ivo, "/api/groups/" + id).andExpect(jsonPath("$.members.length()").value(2));
    }

    @Test
    void nonOwnerMemberCannotAddMembers() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String ivo = token("ivo@example.com", "Ivo");
        token("tea@example.com", "Tea");
        String id = createGroup(ana, "Put");
        addMember(ana, id, "ivo@example.com");

        authedPost(ivo, "/api/groups/" + id + "/members", "{\"email\":\"tea@example.com\"}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_OWNER"));
    }

    @Test
    void outsiderCannotSeeGroup() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String tea = token("tea@example.com", "Tea");
        String id = createGroup(ana, "Put");

        authedGet(tea, "/api/groups/" + id).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_A_MEMBER"));
        authedGet(tea, "/api/groups").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void addingUnknownOrMalformedEmailFails() throws Exception {
        String ana = token("ana@example.com", "Ana");
        String id = createGroup(ana, "Put");

        authedPost(ana, "/api/groups/" + id + "/members", "{\"email\":\"nitko@example.com\"}")
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        authedPost(ana, "/api/groups/" + id + "/members", "{\"email\":\"nije-email\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void groupsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/groups")).andExpect(status().isUnauthorized());
    }
}
