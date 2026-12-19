package translationagency.model;

import java.math.BigDecimal;

public record CalculationResult(
        int characterCount,
        int wordCount,
        int pageCount,
        BigDecimal totalPrice,
        int estimatedDays,
        boolean isUrgent
) {
}
