from decimal import Decimal, ROUND_HALF_UP, ROUND_CEILING
from text_analysis import analyze_text

DEFAULT_PAGES_PER_DAY = Decimal("5")


def calculate_price(
        page_count: int,
        price_per_page,
        urgency_multiplier,
        minimum_price,
        is_urgent: bool = False
) -> Decimal:

    price_per_page = Decimal(str(price_per_page))
    urgency_multiplier = Decimal(str(urgency_multiplier))
    minimum_price = Decimal(str(minimum_price))

    if type(page_count) is not int or page_count <= 0:
        raise ValueError("Количество страниц должно быть положительным целым числом")

    if not price_per_page.is_finite() or price_per_page <= 0:
        raise ValueError("Стоимость страницы должна быть больше нуля")

    if not urgency_multiplier.is_finite() or urgency_multiplier < 1:
        raise ValueError("Коэффициент срочности должен быть не меньше 1")

    if not minimum_price.is_finite() or minimum_price < 0:
        raise ValueError("Минимальная стоимость не может быть отрицательной")

    if not isinstance(is_urgent, bool):
        raise ValueError("Признак срочности должен быть логическим значением")

    total_price = page_count * price_per_page

    if is_urgent:
        total_price *= urgency_multiplier

    total_price = max(total_price, minimum_price)

    return total_price.quantize(
        Decimal("0.01"),
        rounding=ROUND_HALF_UP
    )


def calculate_duration(
        page_count: int,
        pages_per_day=DEFAULT_PAGES_PER_DAY
) -> int:

    pages_per_day = Decimal(str(pages_per_day))

    if type(page_count) is not int or page_count <= 0:
        raise ValueError("Количество страниц должно быть положительным целым числом")

    if not pages_per_day.is_finite() or pages_per_day <= 0:
        raise ValueError("Производительность должна быть больше нуля")

    duration = Decimal(page_count) / pages_per_day

    return int(
        duration.to_integral_value(rounding=ROUND_CEILING)
    )


def calculate_order(
        text: str,
        price_per_page,
        urgency_multiplier,
        minimum_price,
        is_urgent: bool = False,
        pages_per_day=DEFAULT_PAGES_PER_DAY
) -> dict:

    analysis = analyze_text(text)

    page_count = analysis["pageCount"]

    total_price = calculate_price(
        page_count,
        price_per_page,
        urgency_multiplier,
        minimum_price,
        is_urgent
    )

    duration = calculate_duration(
        page_count,
        pages_per_day
    )

    return {
        **analysis,
        "totalPrice": str(total_price),
        "estimatedDays": duration,
        "isUrgent": is_urgent
    }


if __name__ == "__main__":

    sample_text = "Пример текста для перевода. " * 150

    result = calculate_order(
        text=sample_text,
        price_per_page="650.00",
        urgency_multiplier="1.50",
        minimum_price="500.00",
        is_urgent=True,
        pages_per_day="5"
    )

    print(result)
