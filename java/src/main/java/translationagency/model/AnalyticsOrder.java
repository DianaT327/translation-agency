package translationagency.model;

public record AnalyticsOrder(
        String status,
        String sourceLanguageName,
        String targetLanguageName,
        String specializationName
) {
}