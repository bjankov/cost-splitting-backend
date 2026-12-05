package hr.algebra.costsplittingbackend.split.model;

import hr.algebra.costsplittingbackend.split.model.ShareInput;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Izračunati udio jednog sudionika u centima. */
public record Share(UUID participantId, long amountCents) {

    /** Spaja ulaze i izračunate iznose istim redoslijedom (da strategije ne dupliciraju ovaj kod). */
    public static List<Share> zip(List<ShareInput> inputs, long[] amounts) {
        List<Share> shares = new ArrayList<>(inputs.size());
        for (int i = 0; i < inputs.size(); i++) {
            shares.add(new Share(inputs.get(i).participantId(), amounts[i]));
        }
        return List.copyOf(shares);
    }
}
