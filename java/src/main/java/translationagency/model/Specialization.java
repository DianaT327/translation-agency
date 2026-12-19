package translationagency.model;

public record Specialization(
        long id,
        String name,
        String description,
        boolean active
) {
}