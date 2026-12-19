package translationagency.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class TariffEditDto {

    @NotNull(message = "Укажите стоимость страницы")
    @DecimalMin(value = "0.01",
            message = "Стоимость страницы должна быть больше нуля")
    @Digits(integer = 8, fraction = 2,
            message = "Некорректный формат стоимости страницы")
    private BigDecimal pricePerPage;

    @NotNull(message = "Укажите коэффициент срочности")
    @DecimalMin(value = "1.00",
            message = "Коэффициент срочности должен быть не меньше 1")
    @Digits(integer = 3, fraction = 2,
            message = "Некорректный формат коэффициента срочности")
    private BigDecimal urgencyMultiplier = new BigDecimal("1.50");

    @NotNull(message = "Укажите минимальную стоимость заказа")
    @DecimalMin(value = "0.00",
            message = "Минимальная стоимость не может быть отрицательной")
    @Digits(integer = 8, fraction = 2,
            message = "Некорректный формат минимальной стоимости")
    private BigDecimal minimumPrice = new BigDecimal("500.00");

    public BigDecimal getPricePerPage() {
        return pricePerPage;
    }

    public void setPricePerPage(BigDecimal pricePerPage) {
        this.pricePerPage = pricePerPage;
    }

    public BigDecimal getUrgencyMultiplier() {
        return urgencyMultiplier;
    }

    public void setUrgencyMultiplier(BigDecimal urgencyMultiplier) {
        this.urgencyMultiplier = urgencyMultiplier;
    }

    public BigDecimal getMinimumPrice() {
        return minimumPrice;
    }

    public void setMinimumPrice(BigDecimal minimumPrice) {
        this.minimumPrice = minimumPrice;
    }
}
