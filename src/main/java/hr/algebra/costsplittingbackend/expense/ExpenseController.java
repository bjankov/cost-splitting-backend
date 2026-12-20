package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.common.CurrentUser;
import hr.algebra.costsplittingbackend.expense.ExpenseDtos.CreateExpenseRequest;
import hr.algebra.costsplittingbackend.expense.ExpenseDtos.ExpenseResponse;
import hr.algebra.costsplittingbackend.expense.ExpenseDtos.RenameRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/*
 * REST API troškova (Developer 3).
 *
 *  POST  /api/groups/{groupId}/expenses  -> 201, nova SKICA (Composite stablo iz "items")
 *  GET   /api/groups/{groupId}/expenses  -> svi troškovi grupe
 *  POST  /api/expenses/{id}/confirm      -> State: DRAFT -> CONFIRMED (računa podjelu)
 *  POST  /api/expenses/{id}/settle       -> State: CONFIRMED -> SETTLED
 *  POST  /api/expenses/{id}/duplicate    -> 201, Prototype: kopija kao nova skica
 *  PATCH /api/expenses/{id}              -> promjena opisa (samo skica)
 *
 * Nedopušten prijelaz stanja vraća 409 INVALID_EXPENSE_STATE (GlobalExceptionHandler).
 */
@RestController
public class ExpenseController {

    private final ExpenseService service;

    public ExpenseController(ExpenseService service) {
        this.service = service;
    }

    @PostMapping("/api/groups/{groupId}/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId,
                                  @Valid @RequestBody CreateExpenseRequest request) {
        return ExpenseResponse.from(service.create(CurrentUser.id(jwt), groupId, request));
    }

    @GetMapping("/api/groups/{groupId}/expenses")
    public List<ExpenseResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId) {
        return service.list(CurrentUser.id(jwt), groupId).stream().map(ExpenseResponse::from).toList();
    }

    @PostMapping("/api/expenses/{id}/confirm")
    public ExpenseResponse confirm(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ExpenseResponse.from(service.confirm(CurrentUser.id(jwt), id));
    }

    @PostMapping("/api/expenses/{id}/settle")
    public ExpenseResponse settle(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ExpenseResponse.from(service.settle(CurrentUser.id(jwt), id));
    }

    @PostMapping("/api/expenses/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse duplicate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ExpenseResponse.from(service.duplicate(CurrentUser.id(jwt), id));
    }

    @PatchMapping("/api/expenses/{id}")
    public ExpenseResponse rename(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                  @Valid @RequestBody RenameRequest request) {
        return ExpenseResponse.from(service.rename(CurrentUser.id(jwt), id, request.description()));
    }
}
