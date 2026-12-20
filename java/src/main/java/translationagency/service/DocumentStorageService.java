package translationagency.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import translationagency.model.StoredDocument;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private static final long MAX_FILE_SIZE =
            10L * 1024 * 1024;

    private static final byte[] PDF_SIGNATURE =
            "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final Path storagePath;

    public DocumentStorageService(
            @Value("${documents.storage-path}") String storagePath
    ) {
        this.storagePath = Path.of(storagePath)
                .toAbsolutePath()
                .normalize();
    }

    public StoredDocument storePdf(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Выберите PDF-документ"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Размер файла превышает 10 МБ"
            );
        }

        String originalName = getSafeOriginalName(
                file.getOriginalFilename()
        );

        if (!originalName.toLowerCase(Locale.ROOT)
                .endsWith(".pdf")) {

            throw new IllegalArgumentException(
                    "Допускаются только PDF-документы"
            );
        }

        validatePdfSignature(file);

        String storedName = UUID.randomUUID() + ".pdf";

        Path destination = resolvePath(storedName);

        try {

            Files.createDirectories(storagePath);

            try (InputStream input = file.getInputStream()) {
                Files.copy(input, destination);
            }

            return new StoredDocument(
                    originalName,
                    storedName,
                    storedName,
                    "application/pdf",
                    Files.size(destination)
            );

        } catch (IOException e) {

            try {
                Files.deleteIfExists(destination);
            } catch (IOException cleanupException) {
                e.addSuppressed(cleanupException);
            }

            throw new IllegalStateException(
                    "Не удалось сохранить документ", e
            );
        }
    }

    public Path getFile(String filePath) {

        Path path = resolvePath(filePath);

        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException(
                    "Документ не найден"
            );
        }

        return path;
    }

    public void deleteFile(String filePath) {

        Path path = resolvePath(filePath);

        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Не удалось удалить документ", e
            );
        }
    }

    private Path resolvePath(String filePath) {

        if (filePath == null || !filePath.matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-"
                        + "[0-9a-f]{4}-[0-9a-f]{12}\\.pdf"
        )) {
            throw new IllegalArgumentException(
                    "Недопустимый путь к документу"
            );
        }

        Path path = storagePath.resolve(filePath).normalize();

        if (!path.startsWith(storagePath)) {
            throw new IllegalArgumentException(
                    "Недопустимый путь к документу"
            );
        }

        return path;
    }

    private void validatePdfSignature(MultipartFile file) {

        try (InputStream input = file.getInputStream()) {

            byte[] signature = input.readNBytes(
                    PDF_SIGNATURE.length
            );

            if (!Arrays.equals(signature, PDF_SIGNATURE)) {
                throw new IllegalArgumentException(
                        "Файл не является PDF-документом"
                );
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Не удалось прочитать документ", e
            );
        }
    }

    private String getSafeOriginalName(String filename) {

        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException(
                    "Не удалось определить имя файла"
            );
        }

        String normalized = filename.replace('\\', '/');

        String name = normalized.substring(
                normalized.lastIndexOf('/') + 1
        ).trim();

        if (name.isBlank()
                || name.length() > 255
                || name.chars().anyMatch(Character::isISOControl)) {

            throw new IllegalArgumentException(
                    "Недопустимое имя файла"
            );
        }

        return name;
    }
}
