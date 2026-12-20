package translationagency.model;

import java.time.LocalDate;

public record AnalyticsPeriod(
        LocalDate startDate,
        LocalDate endDate,
        String label
) {
}