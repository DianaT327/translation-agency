package translationagency.repository;

import translationagency.dto.OrderCreateDto;
import translationagency.model.Order;
import translationagency.model.OrderDocument;
import translationagency.model.OrderStatus;
import translationagency.model.StoredDocument;
import translationagency.model.TextAnalysisResult;
import java.math.BigDecimal;
import java.time.LocalDate;

import java.util.List;
import java.util.Optional;

public interface OrderRepository {

    long create(
            long clientId,
            long createdBy,
            Long managerId,
            Long tariffId,
            OrderCreateDto dto,
            String sourceText,
            TextAnalysisResult analysis,
            StoredDocument document
    );

    Optional<Long> findClientIdByEmail(String email);

    Optional<Long> findUserIdByEmail(String email);

    List<Order> findAll(
            String search,
            OrderStatus status,
            Long clientId,
            Long translatorId
    );

    Optional<Order> findById(long id);

    List<OrderDocument> findDocumentsByOrderId(long orderId);

    boolean proposeTerms(
            long orderId,
            long managerId,
            Long tariffId,
            BigDecimal totalPrice,
            LocalDate agreedDeadline
    );

    boolean respondToTerms(
            long orderId,
            long clientId,
            long userId,
            boolean accepted
    );
}