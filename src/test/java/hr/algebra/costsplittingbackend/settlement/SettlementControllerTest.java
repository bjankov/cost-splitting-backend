package hr.algebra.costsplittingbackend.settlement;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

/** UNIT test (Dev 4): SettlementController. Ovisi samo o Facade-u, koji je mock. */
class SettlementControllerTest {

    private final SettlementFacade facade = mock(SettlementFacade.class);
    private final SettlementController controller = new SettlementController(facade);
    private final UUID userId = UUID.randomUUID();
    private final UUID groupId = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(userId.toString()).build();

    @Test
    void report_delegatesToFacade() {
        SettlementReport report = new SettlementReport(List.of(), List.of(), 0);
        when(facade.report(userId, groupId)).thenReturn(report);

        assertSame(report, controller.report(jwt, groupId));
    }

    @Test
    void settleAll_wrapsCountInJson() {
        when(facade.settleAll(userId, groupId)).thenReturn(3);

        assertEquals(3, controller.settleAll(jwt, groupId).get("settled"));
    }
}
