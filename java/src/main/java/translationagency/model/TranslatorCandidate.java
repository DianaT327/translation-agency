package translationagency.model;

import java.math.BigDecimal;

public record TranslatorCandidate(
        long translatorId,
        String fullName,
        int experienceYears,
        BigDecimal pagesPerDay,
        int activeOrders,
        int estimatedDays,
        BigDecimal score,
        int rank
) {
}