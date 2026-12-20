package translationagency.model;

import java.math.BigDecimal;

public record TranslatorDashboard(
        long pendingOffers,
        long activeOrders,
        long completedOrders,
        BigDecimal totalReward
) {
}