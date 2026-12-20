package translationagency.model;

import java.math.BigDecimal;
import java.util.List;

public record AnalyticsResult(
        long totalOrders,
        long completedOrders,
        long cancelledOrders,
        long openOrders,
        long paidOrders,
        BigDecimal completionRate,
        BigDecimal cancellationRate,
        BigDecimal totalRevenue,
        BigDecimal averageCheck,
        List<AnalyticsDistributionItem> statusDistribution,
        List<AnalyticsDistributionItem> languagePairDistribution,
        List<AnalyticsDistributionItem> specializationDistribution,
        List<MonthlyRevenue> monthlyRevenue
) {
}