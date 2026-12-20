package translationagency.model;

public enum OrderStatus {

    NEW("Новый"),
    AWAITING_APPROVAL("Ожидает согласования"),
    APPROVED("Условия согласованы"),
    AWAITING_TRANSLATOR("Ожидает переводчика"),
    IN_PROGRESS("В работе"),
    UNDER_REVIEW("На проверке"),
    REVISION_REQUIRED("На доработке"),
    AWAITING_PAYMENT("Ожидает оплаты"),
    READY_FOR_DOWNLOAD("Готов к скачиванию"),
    COMPLETED("Выполнен"),
    CANCELLED("Отменён");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED;
    }
}
