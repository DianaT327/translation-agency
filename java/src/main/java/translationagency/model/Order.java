package translationagency.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record Order(
        long id,
        long clientId,
        String clientName,
        Long managerId,
        Long translatorId,
        String translatorName,
        String title,
        long sourceLanguageId,
        String sourceLanguageName,
        long targetLanguageId,
        String targetLanguageName,
        long specializationId,
        String specializationName,
        Long tariffId,
        String sourceText,
        String clientComment,
        Integer characterCount,
        Integer wordCount,
        Integer pageCount,
        boolean urgent,
        LocalDate desiredDeadline,
        LocalDate agreedDeadline,
        BigDecimal totalPrice,
        BigDecimal translatorReward,
        OrderStatus status,
        String reviewComment,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime completedAt
) {

    public String getLanguagePair() {
        return sourceLanguageName + " → " + targetLanguageName;
    }

    public String getStatusLabel() {
        return status.getLabel();
    }

    public boolean hasTariff() {
        return tariffId != null;
    }

    public boolean isFinal() {
        return status.isFinal();
    }
}
