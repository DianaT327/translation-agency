package translationagency.service;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import translationagency.model.OrderDocument;

import java.nio.file.Path;
import java.util.List;

@Service
public class DocumentDownloadService {

    private final OrderService orderService;
    private final TranslatorWorkService translatorWorkService;
    private final DocumentStorageService documentStorageService;

    public DocumentDownloadService(
            OrderService orderService,
            TranslatorWorkService translatorWorkService,
            DocumentStorageService documentStorageService
    ) {
        this.orderService = orderService;
        this.translatorWorkService = translatorWorkService;
        this.documentStorageService = documentStorageService;
    }

    public OrderDocument getDocument(
            long orderId,
            long documentId,
            Authentication authentication
    ) {

        boolean translator = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_TRANSLATOR")
                );

        List<OrderDocument> documents = translator
                ? translatorWorkService.getDocuments(
                orderId, authentication
        )
                : orderService.getDocuments(
                orderId, authentication
        );

        return documents.stream()
                .filter(document -> document.id() == documentId)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Документ не найден или недоступен"
                ));
    }

    public Resource getResource(OrderDocument document) {

        Path path = documentStorageService.getFile(
                document.filePath()
        );

        Resource resource = new FileSystemResource(path);

        if (!resource.exists() || !resource.isReadable()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Файл документа недоступен"
            );
        }

        return resource;
    }
}