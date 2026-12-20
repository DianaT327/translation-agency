package translationagency.model;

public record StoredDocument(
        String originalName,
        String storedName,
        String filePath,
        String contentType,
        long fileSize
) {
}
