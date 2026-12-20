package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import translationagency.model.Order;
import translationagency.model.OrderStatus;
import translationagency.model.Payment;
import translationagency.repository.OrderRepository;
import translationagency.repository.PaymentRepository;

import java.util.Optional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            OrderService orderService
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.orderService = orderService;
    }

    public void payOrder(
            long orderId,
            Authentication authentication
    ) {

        requireClient(authentication);

        Order order = orderService.getOrder(
                orderId,
                authentication
        );

        if (order.status() != OrderStatus.AWAITING_PAYMENT) {

            throw new IllegalArgumentException(
                    "Заказ не ожидает оплаты"
            );
        }

        if (order.totalPrice() == null
                || order.totalPrice().signum() <= 0) {

            throw new IllegalArgumentException(
                    "Стоимость заказа не определена"
            );
        }

        long clientId = getClientId(authentication);
        long userId = getUserId(authentication);

        boolean paid = paymentRepository.payOrder(
                orderId,
                clientId,
                userId
        );

        if (!paid) {

            throw new IllegalArgumentException(
                    "Не удалось оплатить заказ. Обновите страницу"
            );
        }
    }

    public Optional<Payment> getPayment(
            long orderId,
            Authentication authentication
    ) {

        orderService.getOrder(orderId, authentication);

        return paymentRepository.findByOrderId(orderId);
    }

    public void completeOrder(
            long orderId,
            Authentication authentication
    ) {

        requireClient(authentication);

        Order order = orderService.getOrder(
                orderId,
                authentication
        );

        if (order.status() != OrderStatus.READY_FOR_DOWNLOAD) {

            throw new IllegalArgumentException(
                    "Заказ недоступен для завершения"
            );
        }

        long clientId = getClientId(authentication);
        long userId = getUserId(authentication);

        boolean completed = paymentRepository.completeOrder(
                orderId,
                clientId,
                userId
        );

        if (!completed) {

            throw new IllegalArgumentException(
                    "Не удалось завершить заказ. Обновите страницу"
            );
        }
    }

    private void requireClient(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities()
                .stream()
                .noneMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_CLIENT")
                )) {

            throw new AccessDeniedException(
                    "Операция доступна только клиенту"
            );
        }
    }

    private long getClientId(
            Authentication authentication
    ) {

        return orderRepository
                .findClientIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Клиент не найден"
                ));
    }

    private long getUserId(
            Authentication authentication
    ) {

        return orderRepository
                .findUserIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Учётная запись не найдена"
                ));
    }
}