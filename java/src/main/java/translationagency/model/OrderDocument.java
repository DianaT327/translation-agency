package translationagency.model;

import java.time.OffsetDateTime;

public record OrderDocument(
        long id,
        long orderId,
        long uploadedBy,
        String documentType,
        String originalName,
        String storedName,
        String filePath,
        String contentType,
        long fileSize,
        int versionNumber,
        OffsetDateTime uploadedAt
) {

    public boolean isSource() {
        return "SOURCE".equals(documentType);
    }

    public boolean isTranslation() {
        return "TRANSLATION".equals(documentType);
    }
}
