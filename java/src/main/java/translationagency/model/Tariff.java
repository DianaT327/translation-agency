package translationagency.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Tariff(
        long id,
        long sourceLanguageId,
        String sourceLanguageName,
        long targetLanguageId,
        String targetLanguageName,
        long specializationId,
        String specializationName,
        BigDecimal pricePerPage,
        BigDecimal urgencyMultiplier,
        BigDecimal minimumPrice,
        boolean active,
        OffsetDateTime createdAt
) {

    public String getLanguagePair() {
        return sourceLanguageName + " → " + targetLanguageName;
    }
}
