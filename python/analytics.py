from collections import Counter, defaultdict
from decimal import Decimal, ROUND_HALF_UP
from datetime import date


def calculate_percentage(part: int, total: int) -> float:

    if total == 0:
        return 0.0

    return round(part / total * 100, 2)


def format_money(amount: Decimal) -> str:

    return str(
        amount.quantize(
            Decimal("0.01"),
            rounding=ROUND_HALF_UP
        )
    )


def prepare_distribution(counter: Counter) -> list:

    sorted_items = sorted(
        counter.items(),
        key=lambda item: (-item[1], item[0])
    )

    return [
        {
            "name": name,
            "count": count
        }
        for name, count in sorted_items
    ]


def calculate_analytics(
        orders: list,
        payments: list
) -> dict:

    total_orders = len(orders)

    status_counts = Counter()
    language_pair_counts = Counter()
    specialization_counts = Counter()

    for order in orders:

        status_counts[order["status"]] += 1

        language_pair = (
            order["sourceLanguageName"]
            + " → "
            + order["targetLanguageName"]
        )

        language_pair_counts[language_pair] += 1

        specialization_counts[
            order["specializationName"]
        ] += 1

    completed_orders = status_counts["COMPLETED"]

    cancelled_orders = status_counts["CANCELLED"]

    open_orders = (
        total_orders
        - completed_orders
        - cancelled_orders
    )

    completion_rate = calculate_percentage(
        completed_orders,
        total_orders
    )

    cancellation_rate = calculate_percentage(
        cancelled_orders,
        total_orders
    )

    total_revenue = Decimal("0.00")

    monthly_revenue = defaultdict(
        lambda: Decimal("0.00")
    )

    for payment in payments:

        amount = Decimal(str(payment["amount"]))

        if not amount.is_finite() or amount <= 0:
            raise ValueError(
                "Сумма оплаты должна быть больше нуля"
            )

        paid_date = date.fromisoformat(
            payment["paidDate"]
        )

        month = paid_date.strftime("%Y-%m")

        total_revenue += amount

        monthly_revenue[month] += amount

    paid_orders = len(payments)

    if paid_orders > 0:
        average_check = total_revenue / paid_orders
    else:
        average_check = Decimal("0.00")

    monthly_revenue_result = [
        {
            "month": month,
            "revenue": format_money(amount)
        }
        for month, amount in sorted(
            monthly_revenue.items()
        )
    ]

    return {
        "totalOrders": total_orders,
        "completedOrders": completed_orders,
        "cancelledOrders": cancelled_orders,
        "openOrders": open_orders,
        "paidOrders": paid_orders,
        "completionRate": completion_rate,
        "cancellationRate": cancellation_rate,
        "totalRevenue": format_money(total_revenue),
        "averageCheck": format_money(average_check),
        "statusDistribution": prepare_distribution(
            status_counts
        ),
        "languagePairDistribution": prepare_distribution(
            language_pair_counts
        ),
        "specializationDistribution": prepare_distribution(
            specialization_counts
        ),
        "monthlyRevenue": monthly_revenue_result
    }


if __name__ == "__main__":

    import json

    orders = [
        {
            "status": "COMPLETED",
            "sourceLanguageName": "Русский",
            "targetLanguageName": "Английский",
            "specializationName": "Общая"
        },
        {
            "status": "COMPLETED",
            "sourceLanguageName": "Английский",
            "targetLanguageName": "Русский",
            "specializationName": "Юридическая"
        },
        {
            "status": "IN_PROGRESS",
            "sourceLanguageName": "Русский",
            "targetLanguageName": "Английский",
            "specializationName": "Техническая"
        },
        {
            "status": "AWAITING_PAYMENT",
            "sourceLanguageName": "Русский",
            "targetLanguageName": "Французский",
            "specializationName": "Общая"
        },
        {
            "status": "CANCELLED",
            "sourceLanguageName": "Русский",
            "targetLanguageName": "Английский",
            "specializationName": "Общая"
        }
    ]

    payments = [
        {
            "amount": "2000.00",
            "paidDate": "2026-11-25"
        },
        {
            "amount": "3000.00",
            "paidDate": "2026-12-10"
        }
    ]

    result = calculate_analytics(orders, payments)

    print(
        json.dumps(
            result,
            ensure_ascii=False,
            indent=4
        )
    )
