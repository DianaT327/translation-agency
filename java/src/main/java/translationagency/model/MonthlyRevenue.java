package translationagency.model;

import java.math.BigDecimal;

public record MonthlyRevenue(
        String month,
        BigDecimal revenue
) {
}