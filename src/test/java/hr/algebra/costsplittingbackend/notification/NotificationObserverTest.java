package hr.algebra.costsplittingbackend.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.group.GroupMember;
import hr.algebra.costsplittingbackend.group.GroupService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** UNIT test (Dev 4): NotificationObserver i AuditLogObserver (konkretni promatrači). GroupService i Dispatcher su mockovi. */
class NotificationObserverTest {

    private final GroupService groups = mock(GroupService.class);
    private final NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
    private final UUID groupId = UUID.randomUUID();
    private final UUID ana = UUID.randomUUID();
    private final UUID ivo = UUID.randomUUID();
    private final ExpenseEvent event =
            new ExpenseEvent(ExpenseEvent.Type.CONFIRMED, UUID.randomUUID(), groupId, ana, "Ana", "Večera", 4000);

    @Test
    void mapsGroupMembersToRecipientsAndPassesThemToDispatcher() {
        when(groups.members(groupId)).thenReturn(List.of(
                new GroupMember(ana, "Ana", "ana@example.com"), new GroupMember(ivo, "Ivo", null)));

        new NotificationObserver(groups, dispatcher).onEvent(event);

        @SuppressWarnings({"unchecked", "rawtypes"})
        ArgumentCaptor<List<Recipient>> captor = ArgumentCaptor.forClass((Class) List.class);
        verify(dispatcher).dispatch(org.mockito.ArgumentMatchers.eq(event), captor.capture());
        assertEquals(List.of(new Recipient(ana, "ana@example.com", "Ana"), new Recipient(ivo, null, "Ivo")), captor.getValue());
    }

    @Test
    void auditObserverAcceptsEveryEventTypeWithoutFailing() {
        AuditLogObserver observer = new AuditLogObserver();

        for (ExpenseEvent.Type type : ExpenseEvent.Type.values()) {
            observer.onEvent(new ExpenseEvent(type, UUID.randomUUID(), groupId, ana, "Ana", "x", 1));
        }
    }
}
