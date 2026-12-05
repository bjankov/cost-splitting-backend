package hr.algebra.costsplittingbackend.split;

import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

public final class SplitTestData {
    private SplitTestData() {}

    public static UUID id(int n) { return new UUID(0, n); }

    public static List<ShareInput> equalInputs(int n) {
        return IntStream.rangeClosed(1, n).mapToObj(i -> ShareInput.equalShare(id(i))).toList();
    }

    public static List<ShareInput> inputs(long... values) {
        return IntStream.range(0, values.length).mapToObj(i -> new ShareInput(id(i + 1), values[i])).toList();
    }

    public static long sum(List<Share> shares) {
        return shares.stream().mapToLong(Share::amountCents).sum();
    }

    public static long[] amounts(List<Share> shares) {
        return shares.stream().mapToLong(Share::amountCents).toArray();
    }
}
