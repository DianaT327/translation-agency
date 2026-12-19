package translationagency.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class LanguagePairDto {

    @NotNull(message = "Выберите исходный язык")
    @Positive(message = "Некорректный исходный язык")
    private Long sourceLanguageId;

    @NotNull(message = "Выберите язык перевода")
    @Positive(message = "Некорректный язык перевода")
    private Long targetLanguageId;

    public LanguagePairDto() {
    }

    public LanguagePairDto(
            Long sourceLanguageId,
            Long targetLanguageId
    ) {
        this.sourceLanguageId = sourceLanguageId;
        this.targetLanguageId = targetLanguageId;
    }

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
}