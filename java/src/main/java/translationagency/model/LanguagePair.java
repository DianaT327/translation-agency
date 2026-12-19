package translationagency.model;

public record LanguagePair(
        long sourceLanguageId,
        String sourceLanguageName,
        long targetLanguageId,
        String targetLanguageName
) {

    public String getDisplayName() {
        return sourceLanguageName + " → " + targetLanguageName;
    }
}