package translationagency.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import translationagency.dto.AnalyticsPeriodDto;
import translationagency.model.AnalyticsOrder;
import translationagency.model.AnalyticsPayment;
import translationagency.model.AnalyticsPeriod;
import translationagency.model.AnalyticsResult;
import translationagency.repository.AnalyticsRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private static final ZoneId REPORT_ZONE =
            ZoneId.of("Europe/Moscow");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final AnalyticsRepository analyticsRepository;
    private final PythonService pythonService;
    private final Gson gson = new Gson();

    public AnalyticsService(
            AnalyticsRepository analyticsRepository,
            PythonService pythonService
    ) {
        this.analyticsRepository = analyticsRepository;
        this.pythonService = pythonService;
    }

    public AnalyticsPeriod resolvePeriod(
            AnalyticsPeriodDto dto
    ) {

        LocalDate today = LocalDate.now(REPORT_ZONE);

        if (dto.getPeriod() == null) {
            throw new IllegalArgumentException(
                    "Выберите отчётный период"
            );
        }

        return switch (dto.getPeriod()) {

            case "ALL" -> new AnalyticsPeriod(
                    null,
                    null,
                    "За всё время"
            );

            case "CURRENT_MONTH" -> new AnalyticsPeriod(
                    today.withDayOfMonth(1),
                    today,
                    "Текущий месяц"
            );

            case "PREVIOUS_MONTH" -> {

                LocalDate previousMonth = today.minusMonths(1);

                yield new AnalyticsPeriod(
                        previousMonth.withDayOfMonth(1),
                        previousMonth.withDayOfMonth(
                                previousMonth.lengthOfMonth()
                        ),
                        "Предыдущий месяц"
                );
            }

            case "CURRENT_YEAR" -> new AnalyticsPeriod(
                    today.withDayOfYear(1),
                    today,
                    "Текущий год"
            );

            case "CUSTOM" -> resolveCustomPeriod(
                    dto.getStartDate(),
                    dto.getEndDate(),
                    today
            );

            default -> throw new IllegalArgumentException(
                    "Некорректный отчётный период"
            );
        };
    }

    private AnalyticsPeriod resolveCustomPeriod(
            LocalDate startDate,
            LocalDate endDate,
            LocalDate today
    ) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Укажите начальную и конечную даты"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Начальная дата не может быть позже конечной"
            );
        }

        if (endDate.isAfter(today)) {
            throw new IllegalArgumentException(
                    "Конечная дата не может быть позже текущей даты"
            );
        }

        return new AnalyticsPeriod(
                startDate,
                endDate,
                startDate.format(DATE_FORMAT)
                        + " — "
                        + endDate.format(DATE_FORMAT)
        );
    }

    public AnalyticsResult calculateAnalytics(
            AnalyticsPeriod period,
            Authentication authentication
    ) {

        requireManager(authentication);

        List<AnalyticsOrder> orders =
                analyticsRepository.findOrders(period);

        List<AnalyticsPayment> payments =
                analyticsRepository.findPayments(period);

        Map<String, Object> data = Map.of(
                "orders", orders,
                "payments", payments
        );

        JsonElement response = pythonService.execute(
                "calculateAnalytics",
                data
        );

        AnalyticsResult result = gson.fromJson(
                response,
                AnalyticsResult.class
        );

        if (result == null
                || result.completionRate() == null
                || result.cancellationRate() == null
                || result.totalRevenue() == null
                || result.averageCheck() == null
                || result.statusDistribution() == null
                || result.languagePairDistribution() == null
                || result.specializationDistribution() == null
                || result.monthlyRevenue() == null) {

            throw new IllegalStateException(
                    "Получен некорректный результат расчёта аналитики"
            );
        }

        return result;
    }

    private void requireManager(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                .noneMatch(authority ->
                        authority.getAuthority().equals("ROLE_MANAGER"))) {

            throw new AccessDeniedException("Доступ запрещён");
        }
    }
}