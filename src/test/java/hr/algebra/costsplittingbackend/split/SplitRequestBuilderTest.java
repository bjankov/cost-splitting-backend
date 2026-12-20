package hr.algebra.costsplittingbackend.split;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Builder (Developer 2): gradi isti objekt kao konstruktor i ne zaobilazi validaciju. */
class SplitRequestBuilderTest {

    private static UUID id(int n) { return new UUID(0, n); }

    @Test
    void buildsRequestWithRatioWeights() {
        SplitRequest r = SplitRequest.builder().totalCents(1000).mode(SplitMode.RATIO)
                .participant(id(1), 1).participant(id(2), 3).build();

        assertEquals(1000, r.totalCents());
        assertEquals(SplitMode.RATIO, r.mode());
        assertEquals(2, r.inputs().size());
        assertEquals(3, r.inputs().get(1).value());
    }

    @Test
    void participantWithoutValueIsEqualShare() {
        SplitRequest r = SplitRequest.builder().totalCents(100).participant(id(1)).build();
        assertEquals(SplitMode.EQUAL, r.mode());
        assertEquals(0, r.inputs().get(0).value());
    }

    @Test
    void buildWithoutParticipantsFailsValidation() {
        var e = assertThrows(SplitInputException.class, () -> SplitRequest.builder().totalCents(100).build());
        assertEquals("NO_PARTICIPANTS", e.getCode());
    }

    @Test
    void duplicateParticipantFailsValidation() {
        var e = assertThrows(SplitInputException.class, () ->
                SplitRequest.builder().totalCents(100).participant(id(1)).participant(id(1)).build());
        assertEquals("DUPLICATE_PARTICIPANT", e.getCode());
    }
}
