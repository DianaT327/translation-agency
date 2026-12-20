package translationagency.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

public class OrderTermsDto {

    @NotNull(message = "Укажите стоимость заказа")
    @DecimalMin(
            value = "0.01",
            message = "Стоимость должна быть больше нуля"
    )
    @Digits(
            integer = 10,
            fraction = 2,
            message = "Укажите корректную стоимость"
    )
    private BigDecimal totalPrice;

    @NotNull(message = "Укажите срок выполнения")
    @FutureOrPresent(
            message = "Срок выполнения не может быть в прошлом"
    )
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate agreedDeadline;

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public LocalDate getAgreedDeadline() {
        return agreedDeadline;
    }

    public void setAgreedDeadline(LocalDate agreedDeadline) {
        this.agreedDeadline = agreedDeadline;
    }
}
