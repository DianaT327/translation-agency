package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import translationagency.model.ManagerDashboard;
import translationagency.model.ClientDashboard;
import translationagency.model.TranslatorDashboard;
import translationagency.model.Order;

import translationagency.repository.DashboardRepository;
import translationagency.repository.OrderRepository;
import translationagency.repository.TranslatorWorkRepository;

import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;
    private final OrderRepository orderRepository;
    private final TranslatorWorkRepository translatorWorkRepository;
    private final OrderService orderService;
    private final TranslatorWorkService translatorWorkService;

    private static final int DASHBOARD_ORDER_LIMIT = 5;

    public DashboardService(
            DashboardRepository dashboardRepository,
            OrderRepository orderRepository,
            TranslatorWorkRepository translatorWorkRepository,
            OrderService orderService,
            TranslatorWorkService translatorWorkService
    ) {
        this.dashboardRepository = dashboardRepository;
        this.orderRepository = orderRepository;
        this.translatorWorkRepository = translatorWorkRepository;
        this.orderService = orderService;
        this.translatorWorkService = translatorWorkService;
    }

    public ManagerDashboard getManagerDashboard(
            Authentication authentication
    ) {

        requireRole(authentication, "ROLE_MANAGER");

        return dashboardRepository.getManagerDashboard();
    }

    public ClientDashboard getClientDashboard(
            Authentication authentication
    ) {

        requireRole(authentication, "ROLE_CLIENT");

        long clientId = orderRepository
                .findClientIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Клиент не найден"
                ));

        return dashboardRepository.getClientDashboard(clientId);
    }

    public TranslatorDashboard getTranslatorDashboard(
            Authentication authentication
    ) {

        requireRole(authentication, "ROLE_TRANSLATOR");

        long translatorId = translatorWorkRepository
                .findTranslatorIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Переводчик не найден"
                ));

        return dashboardRepository
                .getTranslatorDashboard(translatorId);
    }

    public List<Order> getRecentOrders(
            Authentication authentication
    ) {

        return orderService
                .getOrders(null, null, authentication)
                .stream()
                .sorted(
                        Comparator.comparing(Order::createdAt)
                                .reversed()
                                .thenComparing(
                                        Comparator.comparingLong(Order::id)
                                                .reversed()
                                )
                )
                .limit(DASHBOARD_ORDER_LIMIT)
                .toList();
    }

    public List<Order> getUpcomingOrders(
            Authentication authentication
    ) {

        requireRole(authentication, "ROLE_TRANSLATOR");

        return translatorWorkService
                .getOrders(null, null, authentication)
                .stream()
                .filter(order ->
                        order.status()
                                == translationagency.model.OrderStatus.IN_PROGRESS
                                || order.status()
                                == translationagency.model.OrderStatus.REVISION_REQUIRED
                )
                .sorted(
                        Comparator.comparing(
                                Order::agreedDeadline,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()
                                )
                        ).thenComparingLong(Order::id)
                )
                .limit(DASHBOARD_ORDER_LIMIT)
                .toList();
    }

    private void requireRole(
            Authentication authentication,
            String role
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities()
                .stream()
                .noneMatch(authority ->
                        authority.getAuthority().equals(role)
                )) {

            throw new AccessDeniedException(
                    "Недостаточно прав для просмотра статистики"
            );
        }
    }
}