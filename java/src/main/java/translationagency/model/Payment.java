package translationagency.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record Payment(
        long id,
        long orderId,
        long clientId,
        BigDecimal amount,
        UUID transactionNumber,
        String paymentMethod,
        OffsetDateTime paidAt
) {

    public String getPaymentMethodLabel() {

        return switch (paymentMethod) {
            case "SIMULATED" -> "Имитационная оплата";
            default -> paymentMethod;
        };
    }
}