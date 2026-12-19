package translationagency.service;

import com.google.gson.JsonElement;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

@Service
public class DocumentService {

    private static final long MAX_FILE_SIZE =
            10L * 1024 * 1024;

    private final PythonService pythonService;

    public DocumentService(PythonService pythonService) {
        this.pythonService = pythonService;
    }

    public String extractText(MultipartFile file) {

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

        String filename = file.getOriginalFilename();

        if (filename == null ||
                !filename.toLowerCase(Locale.ROOT)
                        .endsWith(".pdf")) {

            throw new IllegalArgumentException(
                    "Поддерживаются только PDF-файлы"
            );
        }

        Path temporaryFile = null;

        try {

            try (var input = file.getInputStream()) {

                byte[] signature = input.readNBytes(5);

                if (!java.util.Arrays.equals(
                        signature,
                        new byte[]{37, 80, 68, 70, 45}
                )) {
                    throw new IllegalArgumentException(
                            "Файл не является PDF-документом"
                    );
                }
            }

            temporaryFile = Files.createTempFile(
                    "translation-",
                    ".pdf"
            );

            file.transferTo(temporaryFile);

            JsonElement result = pythonService.execute(
                    "extractPdfText",
                    Map.of(
                            "filePath",
                            temporaryFile.toAbsolutePath().toString()
                    )
            );

            return result.getAsJsonObject()
                    .get("text")
                    .getAsString();

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Не удалось обработать документ", e
            );

        } finally {

            if (temporaryFile != null) {

                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException e) {
                    temporaryFile.toFile().deleteOnExit();
                }
            }
        }
    }
}
