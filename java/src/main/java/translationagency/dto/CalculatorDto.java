package translationagency.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public class CalculatorDto {

    @NotNull(message = "Выберите исходный язык")
    @Positive
    private Long sourceLanguageId;

    @NotNull(message = "Выберите язык перевода")
    @Positive
    private Long targetLanguageId;

    @NotNull(message = "Выберите специализацию")
    @Positive
    private Long specializationId;

    @Size(max = 1000000,
            message = "Текст не должен превышать 1000000 символов")
    private String text;

    private boolean urgent;

    @NotBlank(message = "Выберите способ ввода")
    @Pattern(
            regexp = "TEXT|PDF",
            message = "Некорректный способ ввода"
    )
    private String inputType = "TEXT";

    public Long getSourceLanguageId() {
        return sourceLanguageId;
    }

    public void setSourceLanguageId(Long sourceLanguageId) {
        this.sourceLanguageId = sourceLanguageId;
    }

    public Long getTargetLanguageId() {
        return targetLanguageId;
    }

    public void setTargetLanguageId(Long targetLanguageId) {
        this.targetLanguageId = targetLanguageId;
    }

    public Long getSpecializationId() {
        return specializationId;
    }

    public void setSpecializationId(Long specializationId) {
        this.specializationId = specializationId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isUrgent() {
        return urgent;
    }

    public void setUrgent(boolean urgent) {
        this.urgent = urgent;
    }

    public String getInputType() {
        return inputType;
    }

    public void setInputType(String inputType) {
        this.inputType = inputType;
    }
}
