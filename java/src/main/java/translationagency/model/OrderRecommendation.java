package translationagency.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderRecommendation(
        Long tariffId,
        BigDecimal recommendedPrice,
        int estimatedDays,
        LocalDate recommendedDeadline
) {

    public boolean hasTariff() {
        return tariffId != null;
    }
}
