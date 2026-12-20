package translationagency.model;

import java.math.BigDecimal;

public record AnalyticsPayment(
        BigDecimal amount,
        String paidDate
) {
}