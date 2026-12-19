package translationagency.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class TariffCreateDto extends TariffEditDto {

    @NotNull(message = "Выберите исходный язык")
    @Positive(message = "Некорректный исходный язык")
    private Long sourceLanguageId;

    @NotNull(message = "Выберите язык перевода")
    @Positive(message = "Некорректный язык перевода")
    private Long targetLanguageId;

    @NotNull(message = "Выберите специализацию")
    @Positive(message = "Некорректная специализация")
    private Long specializationId;

    private boolean active = true;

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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
