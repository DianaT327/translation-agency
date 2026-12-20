package translationagency.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record OrderOffer(
        long id,
        long orderId,
        String orderTitle,
        String sourceLanguageName,
        String targetLanguageName,
        String specializationName,
        int pageCount,
        LocalDate agreedDeadline,
        BigDecimal offeredReward,
        String status,
        OffsetDateTime createdAt
) {

    public String getLanguagePair() {
        return sourceLanguageName + " → " + targetLanguageName;
    }

    public String getStatusLabel() {
        return switch (status) {
            case "PENDING" -> "Ожидает ответа";
            case "ACCEPTED" -> "Принято";
            case "REJECTED" -> "Отклонено";
            case "CANCELLED" -> "Отменено";
            default -> status;
        };
    }

    public boolean isPending() {
        return "PENDING".equals(status);
    }
}