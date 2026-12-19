package translationagency.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import translationagency.dto.CalculatorDto;
import translationagency.model.CalculationResult;
import translationagency.model.Tariff;

import java.util.Map;

@Service
public class CalculatorService {

    private final TariffService tariffService;
    private final PythonService pythonService;
    private final DocumentService documentService;

    private final Gson gson = new Gson();

    public CalculatorService(
            TariffService tariffService,
            PythonService pythonService,
            DocumentService documentService
    ) {
        this.tariffService = tariffService;
        this.pythonService = pythonService;
        this.documentService = documentService;
    }

    public CalculationResult calculate(
            CalculatorDto dto,
            MultipartFile file
    ) {

        if (dto.getSourceLanguageId()
                .equals(dto.getTargetLanguageId())) {

            throw new IllegalArgumentException(
                    "Исходный язык и язык перевода должны различаться"
            );
        }

        Tariff tariff = tariffService.getActiveTariff(
                dto.getSourceLanguageId(),
                dto.getTargetLanguageId(),
                dto.getSpecializationId()
        );

        String text;

        if ("PDF".equals(dto.getInputType())) {

            text = documentService.extractText(file);

        } else if ("TEXT".equals(dto.getInputType())) {

            text = dto.getText();

        } else {

            throw new IllegalArgumentException(
                    "Некорректный способ ввода"
            );
        }

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Введите текст для перевода"
            );
        }

        Map<String, Object> data = Map.of(
                "text", text,
                "pricePerPage", tariff.pricePerPage().toPlainString(),
                "urgencyMultiplier", tariff.urgencyMultiplier().toPlainString(),
                "minimumPrice", tariff.minimumPrice().toPlainString(),
                "isUrgent", dto.isUrgent()
        );

        JsonElement result = pythonService.execute(
                "calculateOrder",
                data
        );

        return gson.fromJson(
                result,
                CalculationResult.class
        );
    }
}
