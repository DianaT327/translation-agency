package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import translationagency.model.Order;
import translationagency.model.OrderStatus;
import translationagency.repository.OrderOfferRepository;
import translationagency.repository.OrderRepository;

import java.math.BigDecimal;

@Service
public class OrderOfferService {

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final OrderOfferRepository offerRepository;
    private final TranslatorSelectionService selectionService;

    public OrderOfferService(
            OrderService orderService,
            OrderRepository orderRepository,
            OrderOfferRepository offerRepository,
            TranslatorSelectionService selectionService
    ) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.offerRepository = offerRepository;
        this.selectionService = selectionService;
    }

    public void sendOffer(
            long orderId,
            long translatorId,
            BigDecimal reward,
            Authentication authentication
    ) {

        requireManager(authentication);

        Order order = orderService.getOrder(
                orderId,
                authentication
        );

        if (order.status() != OrderStatus.APPROVED) {

            throw new IllegalArgumentException(
                    "Заказ не готов к назначению переводчика"
            );
        }

        if (reward == null
                || reward.signum() < 0
                || reward.scale() > 2) {

            throw new IllegalArgumentException(
                    "Укажите корректное вознаграждение"
            );
        }

        if (order.totalPrice() == null
                || reward.compareTo(order.totalPrice()) > 0) {

            throw new IllegalArgumentException(
                    "Вознаграждение не может превышать стоимость заказа"
            );
        }

        boolean suitable = selectionService.findCandidates(
                        orderId,
                        authentication
                )
                .stream()
                .anyMatch(candidate ->
                        candidate.translatorId() == translatorId
                );

        if (!suitable) {

            throw new IllegalArgumentException(
                    "Выбранный переводчик недоступен для этого заказа"
            );
        }

        long managerId = orderRepository.findUserIdByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new AccessDeniedException(
                        "Учётная запись менеджера недоступна"
                )
        );

        boolean created = offerRepository.createOffer(
                orderId,
                translatorId,
                managerId,
                reward
        );

        if (!created) {

            throw new IllegalArgumentException(
                    "Данные заказа или переводчика изменились. "
                            + "Обновите страницу."
            );
        }
    }

    private void requireManager(
            Authentication authentication
    ) {

        boolean manager = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_MANAGER")
                );

        if (!manager) {

            throw new AccessDeniedException(
                    "Отправлять предложения может только менеджер"
            );
        }
    }
}