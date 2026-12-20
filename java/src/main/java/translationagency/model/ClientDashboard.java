package translationagency.model;

public record ClientDashboard(
        long totalOrders,
        long activeOrders,
        long completedOrders,
        long awaitingPayment
) {
}