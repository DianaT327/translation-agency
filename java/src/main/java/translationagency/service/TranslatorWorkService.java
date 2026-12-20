package translationagency.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import translationagency.model.Order;
import translationagency.model.OrderDocument;
import translationagency.model.OrderStatus;
import translationagency.repository.OrderRepository;
import translationagency.repository.TranslatorWorkRepository;
import translationagency.model.OrderStatus;
import translationagency.model.StoredDocument;
import translationagency.model.StoredDocument;

import java.util.List;

@Service
public class TranslatorWorkService {

    private final OrderRepository orderRepository;
    private final TranslatorWorkRepository translatorWorkRepository;
    private final DocumentService documentService;
    private final DocumentStorageService documentStorageService;

    public TranslatorWorkService(
            OrderRepository orderRepository,
            TranslatorWorkRepository translatorWorkRepository,
            DocumentService documentService,
            DocumentStorageService documentStorageService
    ) {
        this.orderRepository = orderRepository;
        this.translatorWorkRepository = translatorWorkRepository;
        this.documentService = documentService;
        this.documentStorageService = documentStorageService;
    }

    public List<Order> getOrders(
            String search,
            OrderStatus status,
            Authentication authentication
    ) {

        long translatorId = getTranslatorId(authentication);

        return orderRepository.findAll(
                        search,
                        status,
                        null,
                        translatorId
                )
                .stream()
                .filter(order -> !order.isFinal())
                .toList();
    }

    public List<Order> getHistory(
            Authentication authentication
    ) {

        long translatorId = getTranslatorId(authentication);

        return orderRepository.findAll(
                        null,
                        null,
                        null,
                        translatorId
                )
                .stream()
                .filter(Order::isFinal)
                .toList();
    }

    public Order getOrder(
            long orderId,
            Authentication authentication
    ) {

        long translatorId = getTranslatorId(authentication);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Заказ не найден"
                ));

        if (order.translatorId() == null
                || order.translatorId() != translatorId) {

            throw new AccessDeniedException(
                    "Этот заказ вам не назначен"
            );
        }

        return order;
    }

    public List<OrderDocument> getDocuments(
            long orderId,
            Authentication authentication
    ) {

        getOrder(orderId, authentication);

        return orderRepository.findDocumentsByOrderId(orderId);
    }

    private long getTranslatorId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities()
                .stream()
                .noneMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_TRANSLATOR")
                )) {

            throw new AccessDeniedException(
                    "Доступ разрешён только переводчикам"
            );
        }

        return translatorWorkRepository
                .findTranslatorIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Учётная запись переводчика не найдена"
                ));
    }

    public void submitTranslation(
            long orderId,
            MultipartFile file,
            Authentication authentication
    ) {

        long translatorId = getTranslatorId(authentication);

        Order order = getOrder(orderId, authentication);

        if (order.status() != OrderStatus.IN_PROGRESS
                && order.status() != OrderStatus.REVISION_REQUIRED) {

            throw new IllegalArgumentException(
                    "Загрузка перевода недоступна в текущем состоянии заказа"
            );
        }

        long userId = orderRepository
                .findUserIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Учётная запись пользователя не найдена"
                ));

        documentService.extractText(file);

        StoredDocument document = documentStorageService.storePdf(file);

        try {

            boolean submitted = translatorWorkRepository.submitTranslation(
                    orderId,
                    translatorId,
                    userId,
                    document
            );

            if (!submitted) {
                throw new IllegalArgumentException(
                        "Состояние заказа изменилось. Обновите страницу"
                );
            }

        } catch (RuntimeException exception) {

            try {
                documentStorageService.deleteFile(document.filePath());

            } catch (RuntimeException cleanupException) {

                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }
}