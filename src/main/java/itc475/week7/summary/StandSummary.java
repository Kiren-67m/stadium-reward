package itc475.week7.summary;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public record StandSummary(
        String standPosition,
        int numberOfAvailableSeats,
        int numberOfPreferredSeats,
        BigDecimal discountPrice,
        BigDecimal estimatedTotalEarnings) {

    public String discountPriceText() {
        return money(discountPrice);
    }

    public String estimatedTotalEarningsText() {
        return money(estimatedTotalEarnings);
    }

    private static String money(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(amount);
    }
}
