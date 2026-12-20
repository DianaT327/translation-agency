package translationagency.service;

import com.google.gson.Gson;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import translationagency.dto.OrderCreateDto;
import translationagency.dto.OrderTermsDto;
import translationagency.model.*;
import translationagency.repository.OrderRepository;
import translationagency.repository.ReferenceRepository;
import translationagency.repository.TariffRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ReferenceRepository referenceRepository;
    private final TariffRepository tariffRepository;

    private final ClientService clientService;
    private final PythonService pythonService;
    private final DocumentService documentService;
    private final DocumentStorageService documentStorageService;

    private final Gson gson = new Gson();

    public OrderService(
            OrderRepository orderRepository,
            ReferenceRepository referenceRepository,
            TariffRepository tariffRepository,
            ClientService clientService,
            PythonService pythonService,
            DocumentService documentService,
            DocumentStorageService documentStorageService
    ) {
        this.orderRepository = orderRepository;
        this.referenceRepository = referenceRepository;
        this.tariffRepository = tariffRepository;
        this.clientService = clientService;
        this.pythonService = pythonService;
        this.documentService = documentService;
        this.documentStorageService = documentStorageService;
    }

    public long createOrder(
            OrderCreateDto dto,
            MultipartFile file,
            Authentication authentication
    ) {

        boolean manager = isManager(authentication);

        if (!manager && !isClient(authentication)) {
            throw new AccessDeniedException(
                    "Недостаточно прав для создания заказа"
            );
        }

        long createdBy = getUserId(authentication);

        long clientId;

        if (manager) {

            if (dto.getClientId() == null) {
                throw new IllegalArgumentException(
                        "Выберите клиента"
                );
            }

            Client client = clientService.getClient(
                    dto.getClientId()
            );

            if (!client.isActive()) {
                throw new IllegalArgumentException(
                        "Учётная запись клиента заблокирована"
                );
            }

            clientId = dto.getClientId();

        } else {

            clientId = getCurrentClientId(authentication);
        }

        validateOrder(dto);

        String text = switch (dto.getInputType()) {

            case "TEXT" -> dto.getText();

            case "PDF" -> documentService.extractText(file);

            default -> throw new IllegalArgumentException(
                    "Недопустимый способ ввода текста"
            );
        };

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Введите исходный текст или загрузите PDF"
            );
        }

        if (text.length() > 1_000_000) {
            throw new IllegalArgumentException(
                    "Текст превышает допустимый объём"
            );
        }

        TextAnalysisResult analysis = gson.fromJson(
                pythonService.execute(
                        "analyzeText",
                        Map.of("text", text)
                ),
                TextAnalysisResult.class
        );

        Long tariffId = tariffRepository.findActiveTariff(
                dto.getSourceLanguageId(),
                dto.getTargetLanguageId(),
                dto.getSpecializationId()
        ).map(Tariff::id).orElse(null);

        Long managerId = manager ? createdBy : null;

        StoredDocument document = null;

        try {

            if ("PDF".equals(dto.getInputType())) {
                document = documentStorageService.storePdf(file);
            }

            String sourceText = "TEXT".equals(dto.getInputType())
                    ? text
                    : null;

            return orderRepository.create(
                    clientId,
                    createdBy,
                    managerId,
                    tariffId,
                    dto,
                    sourceText,
                    analysis,
                    document
            );

        } catch (RuntimeException e) {

            if (document != null) {

                try {
                    documentStorageService.deleteFile(
                            document.filePath()
                    );

                } catch (RuntimeException cleanupException) {

                    e.addSuppressed(cleanupException);
                }
            }

            throw e;
        }
    }

    private void validateOrder(OrderCreateDto dto) {

        if (dto.getTitle() == null
                || dto.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Введите название заказа"
            );
        }

        if (dto.getSourceLanguageId() == null
                || dto.getTargetLanguageId() == null
                || dto.getSpecializationId() == null) {
            throw new IllegalArgumentException(
                    "Укажите языки и специализацию"
            );
        }

        if (dto.getSourceLanguageId().equals(
                dto.getTargetLanguageId()
        )) {
            throw new IllegalArgumentException(
                    "Исходный язык и язык перевода должны различаться"
            );
        }

        boolean sourceExists =
                referenceRepository.findActiveLanguages()
                        .stream()
                        .anyMatch(language ->
                                language.id() ==
                                        dto.getSourceLanguageId()
                        );

        boolean targetExists =
                referenceRepository.findActiveLanguages()
                        .stream()
                        .anyMatch(language ->
                                language.id() ==
                                        dto.getTargetLanguageId()
                        );

        if (!sourceExists || !targetExists) {
            throw new IllegalArgumentException(
                    "Выбранный язык недоступен"
            );
        }

        boolean specializationExists =
                referenceRepository.findActiveSpecializations()
                        .stream()
                        .anyMatch(specialization ->
                                specialization.id() ==
                                        dto.getSpecializationId()
                        );

        if (!specializationExists) {
            throw new IllegalArgumentException(
                    "Выбранная специализация недоступна"
            );
        }

        if (dto.getDesiredDeadline() == null
                || dto.getDesiredDeadline().isBefore(
                LocalDate.now()
        )) {
            throw new IllegalArgumentException(
                    "Укажите корректный срок выполнения"
            );
        }

        if (!"TEXT".equals(dto.getInputType())
                && !"PDF".equals(dto.getInputType())) {
            throw new IllegalArgumentException(
                    "Недопустимый способ ввода текста"
            );
        }
    }

    public List<Order> getOrders(
            String search,
            OrderStatus status,
            Authentication authentication
    ) {

        if (isManager(authentication)) {
            return orderRepository.findAll(
                    search, status, null, null
            );
        }

        if (isClient(authentication)) {
            return orderRepository.findAll(
                    search,
                    status,
                    getCurrentClientId(authentication),
                    null
            );
        }

        throw new AccessDeniedException(
                "Недостаточно прав"
        );
    }

    public Order getOrder(
            long id,
            Authentication authentication
    ) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Заказ не найден"
                        )
                );

        if (isManager(authentication)) {
            return order;
        }

        if (isClient(authentication)
                && order.clientId() ==
                getCurrentClientId(authentication)) {
            return order;
        }

        throw new AccessDeniedException(
                "Нет доступа к данному заказу"
        );
    }

    public List<OrderDocument> getDocuments(
            long orderId,
            Authentication authentication
    ) {

        Order order = getOrder(orderId, authentication);

        List<OrderDocument> documents =
                orderRepository.findDocumentsByOrderId(orderId);

        if (isManager(authentication)) {
            return documents;
        }

        boolean paid =
                order.status() == OrderStatus.READY_FOR_DOWNLOAD
                        || order.status() == OrderStatus.COMPLETED;

        int latestVersion = documents.stream()
                .filter(OrderDocument::isTranslation)
                .mapToInt(OrderDocument::versionNumber)
                .max()
                .orElse(0);

        return documents.stream()
                .filter(document ->
                        document.isSource()
                                || (paid
                                && document.isTranslation()
                                && document.versionNumber()
                                == latestVersion)
                )
                .toList();
    }

    public List<Language> getLanguages() {
        return referenceRepository.findActiveLanguages();
    }

    public List<Specialization> getSpecializations() {
        return referenceRepository.findActiveSpecializations();
    }

    public List<Client> getClients() {
        return clientService.getClients(
                null, null, true
        );
    }

    private long getUserId(Authentication authentication) {

        return orderRepository.findUserIdByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new AccessDeniedException(
                        "Пользователь недоступен"
                )
        );
    }

    private long getCurrentClientId(
            Authentication authentication
    ) {

        return orderRepository.findClientIdByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new AccessDeniedException(
                        "Клиент недоступен"
                )
        );
    }

    private boolean isManager(
            Authentication authentication
    ) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_MANAGER")
                );
    }

    private boolean isClient(
            Authentication authentication
    ) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_CLIENT")
                );
    }

    public OrderRecommendation getRecommendation(
            long orderId,
            Authentication authentication
    ) {

        requireManager(authentication);

        Order order = getOrder(orderId, authentication);

        if (order.status() != OrderStatus.NEW) {
            throw new IllegalArgumentException(
                    "Заказ уже находится в обработке"
            );
        }

        Optional<Tariff> tariffOptional =
                tariffRepository.findActiveTariff(
                        order.sourceLanguageId(),
                        order.targetLanguageId(),
                        order.specializationId()
                );

        int estimatedDays = pythonService.execute(
                        "calculateDuration",
                        Map.of(
                                "pageCount", order.pageCount(),
                                "pagesPerDay", 5
                        )
                ).getAsJsonObject()
                .get("estimatedDays")
                .getAsInt();

        LocalDate recommendedDeadline =
                LocalDate.now().plusDays(estimatedDays);

        if (tariffOptional.isEmpty()) {
            return new OrderRecommendation(
                    null,
                    null,
                    estimatedDays,
                    recommendedDeadline
            );
        }

        Tariff tariff = tariffOptional.get();

        BigDecimal recommendedPrice = pythonService.execute(
                        "calculatePrice",
                        Map.of(
                                "pageCount", order.pageCount(),
                                "pricePerPage",
                                tariff.pricePerPage().toPlainString(),
                                "urgencyMultiplier",
                                tariff.urgencyMultiplier().toPlainString(),
                                "minimumPrice",
                                tariff.minimumPrice().toPlainString(),
                                "isUrgent", order.urgent()
                        )
                ).getAsJsonObject()
                .get("totalPrice")
                .getAsBigDecimal();

        return new OrderRecommendation(
                tariff.id(),
                recommendedPrice,
                estimatedDays,
                recommendedDeadline
        );
    }

    public void proposeTerms(
            long orderId,
            OrderTermsDto dto,
            Authentication authentication
    ) {

        requireManager(authentication);

        Order order = getOrder(orderId, authentication);

        if (order.status() != OrderStatus.NEW) {
            throw new IllegalArgumentException(
                    "Условия этого заказа уже были определены"
            );
        }

        if (dto.getTotalPrice() == null
                || dto.getTotalPrice().compareTo(
                new BigDecimal("0.01")
        ) < 0
                || dto.getTotalPrice().compareTo(
                new BigDecimal("9999999999.99")
        ) > 0
                || dto.getTotalPrice().scale() > 2) {

            throw new IllegalArgumentException(
                    "Укажите корректную стоимость заказа"
            );
        }

        if (dto.getAgreedDeadline() == null
                || dto.getAgreedDeadline().isBefore(
                LocalDate.now()
        )) {

            throw new IllegalArgumentException(
                    "Укажите корректный срок выполнения"
            );
        }

        long managerId = getUserId(authentication);

        Long tariffId = tariffRepository.findActiveTariff(
                order.sourceLanguageId(),
                order.targetLanguageId(),
                order.specializationId()
        ).map(Tariff::id).orElse(null);

        boolean updated = orderRepository.proposeTerms(
                orderId,
                managerId,
                tariffId,
                dto.getTotalPrice(),
                dto.getAgreedDeadline()
        );

        if (!updated) {
            throw new IllegalArgumentException(
                    "Состояние заказа изменилось. Обновите страницу."
            );
        }
    }

    public void respondToTerms(
            long orderId,
            boolean accepted,
            Authentication authentication
    ) {

        if (!isClient(authentication)) {
            throw new AccessDeniedException(
                    "Только клиент может согласовать условия"
            );
        }

        Order order = getOrder(orderId, authentication);

        if (order.status() != OrderStatus.AWAITING_APPROVAL) {
            throw new IllegalArgumentException(
                    "Заказ не ожидает согласования"
            );
        }

        long clientId = getCurrentClientId(authentication);
        long userId = getUserId(authentication);

        boolean updated = orderRepository.respondToTerms(
                orderId,
                clientId,
                userId,
                accepted
        );

        if (!updated) {
            throw new IllegalArgumentException(
                    "Состояние заказа изменилось. Обновите страницу."
            );
        }
    }

    private void requireManager(
            Authentication authentication
    ) {

        if (!isManager(authentication)) {
            throw new AccessDeniedException(
                    "Операция доступна только менеджеру"
            );
        }
    }
}
