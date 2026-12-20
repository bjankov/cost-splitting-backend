package hr.algebra.costsplittingbackend.split;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.split.dto.SplitCalculateRequest;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** UNIT test (Dev 2): SplitController. SplitCalculator je mock; provjerava se pretvorba DTO-a u SplitRequest (Builder). */
class SplitControllerTest {

    private final SplitCalculator calculator = mock(SplitCalculator.class);
    private final SplitController controller = new SplitController(calculator);
    private final UUID ana = UUID.randomUUID();
    private final UUID ivo = UUID.randomUUID();

    @Test
    void buildsRequestFromDtoAndReturnsCalculatedShares() {
        List<Share> shares = List.of(new Share(ana, 250), new Share(ivo, 750));
        when(calculator.calculate(any(SplitRequest.class))).thenReturn(shares);

        List<Share> result = controller.calculate(new SplitCalculateRequest(1000, SplitMode.RATIO, List.of(
                new SplitCalculateRequest.Participant(ana, 1), new SplitCalculateRequest.Participant(ivo, 3))));

        assertSame(shares, result);
        ArgumentCaptor<SplitRequest> captor = ArgumentCaptor.forClass(SplitRequest.class);
        verify(calculator).calculate(captor.capture());
        assertEquals(1000, captor.getValue().totalCents());
        assertEquals(SplitMode.RATIO, captor.getValue().mode());
        assertEquals(List.of(ana, ivo), captor.getValue().inputs().stream().map(i -> i.participantId()).toList());
        assertEquals(List.of(1L, 3L), captor.getValue().inputs().stream().map(i -> i.value()).toList());
    }
}
