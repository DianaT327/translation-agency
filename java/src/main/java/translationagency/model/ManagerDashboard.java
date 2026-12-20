package translationagency.model;

import java.math.BigDecimal;

public record ManagerDashboard(
        long totalOrders,
        long activeOrders,
        long completedOrders,
        BigDecimal totalRevenue
) {
}