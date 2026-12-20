package translationagency.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import translationagency.model.OrderDocument;
import translationagency.service.DocumentDownloadService;

import java.nio.charset.StandardCharsets;

@Controller
public class DocumentDownloadController {

    private final DocumentDownloadService documentDownloadService;

    public DocumentDownloadController(
            DocumentDownloadService documentDownloadService
    ) {
        this.documentDownloadService = documentDownloadService;
    }

    @GetMapping({
            "/manager/orders/{orderId}/documents/{documentId}/download",
            "/client/orders/{orderId}/documents/{documentId}/download",
            "/translator/orders/{orderId}/documents/{documentId}/download"
    })
    public ResponseEntity<Resource> download(
            @PathVariable long orderId,
            @PathVariable long documentId,
            Authentication authentication
    ) {

        OrderDocument document = documentDownloadService.getDocument(
                orderId,
                documentId,
                authentication
        );

        Resource resource = documentDownloadService.getResource(
                document
        );

        ContentDisposition disposition = ContentDisposition
                .attachment()
                .filename(
                        document.originalName(),
                        StandardCharsets.UTF_8
                )
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .body(resource);
    }
}