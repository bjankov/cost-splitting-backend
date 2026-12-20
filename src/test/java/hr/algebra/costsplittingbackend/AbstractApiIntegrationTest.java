package hr.algebra.costsplittingbackend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Zajednička osnova INTEGRACIJSKIH testova koji zovu zaštićene rute (Dev 1 održava).
 * Nadograđuje {@link AbstractIntegrationTest} (pravi Spring kontekst + PostgreSQL u Testcontainersu, bez mockova)
 * pomoćnim metodama: registracija i prijava korisnika te pozivi s Bearer tokenom.
 */
public abstract class AbstractApiIntegrationTest extends AbstractIntegrationTest {

    public static final String PASSWORD = "Lozinka123";

    /** Registrira korisnika kroz API i vraća njegov access token. */
    protected String token(String email, String fullName) throws Exception {
        postJson("/api/auth/register", """
                {"email":"%s","password":"%s","fullName":"%s"}""".formatted(email, PASSWORD, fullName))
                .andExpect(status().isCreated());
        MvcResult login = postJson("/api/auth/login", """
                {"identifier":"%s","password":"%s"}""".formatted(email, PASSWORD)).andReturn();
        return field(login, "$.accessToken");
    }

    protected String userId(String email) {
        return jdbc.queryForObject("SELECT id::text FROM users WHERE email = ?", String.class, email);
    }

    protected ResultActions authedPost(String token, String url, String body) throws Exception {
        MockHttpServletRequestBuilder request = post(url).header("Authorization", "Bearer " + token);
        return mvc.perform(withBody(request, body));
    }

    protected ResultActions authedPatch(String token, String url, String body) throws Exception {
        MockHttpServletRequestBuilder request = patch(url).header("Authorization", "Bearer " + token);
        return mvc.perform(withBody(request, body));
    }

    protected ResultActions authedGet(String token, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    private static MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder request, String body) {
        return body == null ? request
                : request.contentType(MediaType.APPLICATION_JSON).characterEncoding("UTF-8").content(body);
    }

    /** Kreira grupu kao vlasnik i vraća njezin ID. */
    protected String createGroup(String ownerToken, String name) throws Exception {
        return field(authedPost(ownerToken, "/api/groups", "{\"name\":\"%s\"}".formatted(name))
                .andExpect(status().isCreated()).andReturn(), "$.id");
    }

    protected void addMember(String ownerToken, String groupId, String email) throws Exception {
        authedPost(ownerToken, "/api/groups/" + groupId + "/members", "{\"email\":\"%s\"}".formatted(email))
                .andExpect(status().isNoContent());
    }

    /** Kreira trošak (EQUAL, jedna stavka, svi članovi) i vraća njegov ID. */
    protected String createExpense(String token, String groupId, String description, long cents) throws Exception {
        return field(authedPost(token, "/api/groups/" + groupId + "/expenses", """
                {"description":"%s","splitMode":"EQUAL","items":[{"name":"Stavka","amountCents":%d}]}"""
                .formatted(description, cents)).andExpect(status().isCreated()).andReturn(), "$.id");
    }
}
