package translationagency.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class OrderCreateDto extends CalculatorDto {

    @Positive
    private Long clientId;

    @NotBlank(message = "Введите название заказа")
    @Size(
            max = 255,
            message = "Название не должно превышать 255 символов"
    )
    private String title;

    @NotNull(message = "Укажите желаемый срок выполнения")
    @FutureOrPresent(message = "Дата не может быть в прошлом")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desiredDeadline;

    @Size(
            max = 5000,
            message = "Комментарий не должен превышать 5000 символов"
    )
    private String clientComment;

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getDesiredDeadline() {
        return desiredDeadline;
    }

    public void setDesiredDeadline(LocalDate desiredDeadline) {
        this.desiredDeadline = desiredDeadline;
    }

    public String getClientComment() {
        return clientComment;
    }

    public void setClientComment(String clientComment) {
        this.clientComment = clientComment;
    }
}
