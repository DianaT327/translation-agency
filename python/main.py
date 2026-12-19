import sys
import json


from decimal import DecimalException

from text_analysis import analyze_text

from calculator import (
    calculate_price,
    calculate_duration,
    calculate_order
)

from translator_selection import rank_translators
from analytics import calculate_analytics
from document_parser import extract_pdf_text


def process_request(request: dict) -> dict:

    if not isinstance(request, dict):
        raise ValueError("Запрос должен быть JSON-объектом")

    operation = request.get("operation")
    data = request.get("data", {})

    if not isinstance(data, dict):
        raise ValueError("Параметры должны быть JSON-объектом")

    if operation == "extractPdfText":

        result = {
            "text": extract_pdf_text(data["filePath"])
        }

    elif operation == "analyzeText":

        result = analyze_text(data["text"])

    elif operation == "calculatePrice":

        price = calculate_price(
            data["pageCount"],
            data["pricePerPage"],
            data["urgencyMultiplier"],
            data["minimumPrice"],
            data.get("isUrgent", False)
        )

        result = {
            "totalPrice": str(price)
        }

    elif operation == "calculateDuration":

        duration = calculate_duration(
            data["pageCount"],
            data.get("pagesPerDay", "5")
        )

        result = {
            "estimatedDays": duration
        }

    elif operation == "calculateOrder":

        result = calculate_order(
            text=data["text"],
            price_per_page=data["pricePerPage"],
            urgency_multiplier=data["urgencyMultiplier"],
            minimum_price=data["minimumPrice"],
            is_urgent=data.get("isUrgent", False),
            pages_per_day=data.get("pagesPerDay", "5")
        )

    elif operation == "rankTranslators":

        result = rank_translators(
            translators=data["translators"],
            source_language_id=data["sourceLanguageId"],
            target_language_id=data["targetLanguageId"],
            specialization_id=data["specializationId"],
            page_count=data["pageCount"]
        )

    elif operation == "calculateAnalytics":

        result = calculate_analytics(
            orders=data["orders"],
            payments=data["payments"]
        )

    else:
        raise ValueError(
            f"Неизвестная операция: {operation}"
        )

    return {
        "success": True,
        "data": result
    }


def main():

    sys.stdin.reconfigure(encoding="utf-8")
    sys.stdout.reconfigure(encoding="utf-8")

    try:

        raw_request = sys.stdin.read()
        request = json.loads(raw_request)
        response = process_request(request)

    except json.JSONDecodeError:

        response = {
            "success": False,
            "error": "Некорректный формат JSON"
        }

    except KeyError as error:

        response = {
            "success": False,
            "error": (
                f"Отсутствует обязательный параметр: "
                f"{error.args[0]}"
            )
        }

    except (
        ValueError,
        TypeError,
        DecimalException,
        OverflowError
    ) as error:

        response = {
            "success": False,
            "error": str(error)
        }

    print(
        json.dumps(
            response,
            ensure_ascii=False,
            allow_nan=False
        )
    )


if __name__ == "__main__":
    main()
