package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import translationagency.model.Order;
import translationagency.model.OrderStatus;
import translationagency.repository.OrderRepository;
import translationagency.repository.OrderReviewRepository;

@Service
public class OrderReviewService {

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final OrderReviewRepository orderReviewRepository;

    public OrderReviewService(
            OrderService orderService,
            OrderRepository orderRepository,
            OrderReviewRepository orderReviewRepository
    ) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.orderReviewRepository = orderReviewRepository;
    }

    public void reviewTranslation(
            long orderId,
            boolean approved,
            String comment,
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities()
                .stream()
                .noneMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_MANAGER")
                )) {

            throw new AccessDeniedException(
                    "Проверять переводы может только менеджер"
            );
        }

        Order order = orderService.getOrder(
                orderId,
                authentication
        );

        if (order.status() != OrderStatus.UNDER_REVIEW) {

            throw new IllegalArgumentException(
                    "Заказ не находится на проверке"
            );
        }

        String normalizedComment = comment == null
                ? ""
                : comment.strip();

        if (!approved && normalizedComment.isBlank()) {

            throw new IllegalArgumentException(
                    "Укажите замечания для доработки перевода"
            );
        }

        if (!approved && normalizedComment.length() > 5000) {

            throw new IllegalArgumentException(
                    "Комментарий не должен превышать 5000 символов"
            );
        }

        long managerId = orderRepository
                .findUserIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Учётная запись менеджера не найдена"
                ));

        boolean reviewed = orderReviewRepository.reviewTranslation(
                orderId,
                managerId,
                approved,
                approved ? null : normalizedComment
        );

        if (!reviewed) {

            throw new IllegalArgumentException(
                    "Не удалось сохранить решение. Обновите страницу"
            );
        }
    }
}