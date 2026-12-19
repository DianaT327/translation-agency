package translationagency.model;

public record Language(
        long id,
        String name,
        String code,
        boolean active
) {
}