package hr.algebra.costsplittingbackend.settlement;

import hr.algebra.costsplittingbackend.common.CurrentUser;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*
 * REST API salda (Developer 4). Controller je namjerno tanak: ovisi samo o
 * {@link SettlementFacade} (obrazac Facade), ne o podsustavima.
 *
 *  GET  /api/groups/{groupId}/settlement             -> salda i predložene uplate
 *  POST /api/groups/{groupId}/settlement/settle-all  -> {"settled": n}
 */
@RestController
@RequestMapping("/api/groups/{groupId}/settlement")
public class SettlementController {

    private final SettlementFacade facade;

    public SettlementController(SettlementFacade facade) {
        this.facade = facade;
    }

    @GetMapping
    public SettlementReport report(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId) {
        return facade.report(CurrentUser.id(jwt), groupId);
    }

    @PostMapping("/settle-all")
    public Map<String, Integer> settleAll(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId) {
        return Map.of("settled", facade.settleAll(CurrentUser.id(jwt), groupId));
    }
}
