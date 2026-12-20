package translationagency.model;

public record TextAnalysisResult(
        int characterCount,
        int wordCount,
        int pageCount
) {
}
