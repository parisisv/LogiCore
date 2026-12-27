package domain;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A complete delivery uses positive whole cartons and one line per SKU. */
public final class ReceivingLines {
    public record Line(BigInteger skuId, long cartons) {
        public Line {
            if (skuId == null || skuId.signum() <= 0 || skuId.bitLength() > 64) {
                throw new IllegalArgumentException("Select a valid SKU ID.");
            }
            if (cartons < 1 || cartons > 4_294_967_295L) {
                throw new IllegalArgumentException("Cartons must be between 1 and 4294967295.");
            }
        }
    }

    private final List<Line> lines;

    public ReceivingLines(List<Line> input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("Enter at least one SKU line.");
        }
        List<Line> sorted = new ArrayList<>(input);
        if (sorted.contains(null)) {
            throw new IllegalArgumentException("A delivery line is missing.");
        }
        sorted.sort(Comparator.comparing(Line::skuId));
        BigInteger previous = null;
        for (Line line : sorted) {
            if (line.skuId().equals(previous)) {
                throw new IllegalArgumentException("Duplicate SKU " + previous + ".");
            }
            previous = line.skuId();
        }
        lines = List.copyOf(sorted);
    }

    public List<Line> inSkuOrder() {
        return lines;
    }

    public void requireExactReceipt(ReceivingLines accepted) {
        if (!lines.equals(accepted.lines)) {
            throw new IllegalArgumentException("Confirm every expected SKU exactly once with its full quantity.");
        }
    }
}
