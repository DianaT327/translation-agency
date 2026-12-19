from calculator import calculate_duration

EXPERIENCE_WEIGHT = 0.3
PRODUCTIVITY_WEIGHT = 0.4
WORKLOAD_WEIGHT = 0.3


def is_suitable(
        translator: dict,
        source_language_id: int,
        target_language_id: int,
        specialization_id: int
) -> bool:

    if not translator["active"]:
        return False

    if not translator["available"]:
        return False

    has_language_pair = any(
        pair["sourceLanguageId"] == source_language_id
        and pair["targetLanguageId"] == target_language_id
        for pair in translator["languagePairs"]
    )

    if not has_language_pair:
        return False

    if specialization_id not in translator["specializationIds"]:
        return False

    return True


def rank_translators(
        translators: list,
        source_language_id: int,
        target_language_id: int,
        specialization_id: int,
        page_count: int
) -> list:

    if source_language_id == target_language_id:
        raise ValueError("Исходный язык и язык перевода должны различаться")

    if type(page_count) is not int or page_count <= 0:
        raise ValueError("Количество страниц должно быть положительным целым числом")

    suitable_translators = []

    for translator in translators:

        if is_suitable(
                translator,
                source_language_id,
                target_language_id,
                specialization_id
        ):

            if translator["experienceYears"] < 0:
                raise ValueError("Опыт работы не может быть отрицательным")

            if translator["pagesPerDay"] <= 0:
                raise ValueError("Производительность должна быть больше нуля")

            if translator["activeOrders"] < 0:
                raise ValueError("Количество заказов не может быть отрицательным")

            suitable_translators.append(translator)

    if not suitable_translators:
        return []

    max_experience = max(
        translator["experienceYears"]
        for translator in suitable_translators
    )

    max_productivity = max(
        translator["pagesPerDay"]
        for translator in suitable_translators
    )

    results = []

    for translator in suitable_translators:

        experience_score = (
            translator["experienceYears"] / max_experience
            if max_experience > 0
            else 0
        )

        productivity_score = (
            translator["pagesPerDay"] / max_productivity
        )

        workload_score = (
            1 / (1 + translator["activeOrders"])
        )

        score = (
            EXPERIENCE_WEIGHT * experience_score
            + PRODUCTIVITY_WEIGHT * productivity_score
            + WORKLOAD_WEIGHT * workload_score
        ) * 100

        estimated_days = calculate_duration(
            page_count,
            translator["pagesPerDay"]
        )

        results.append({
            "translatorId": translator["id"],
            "fullName": translator["fullName"],
            "experienceYears": translator["experienceYears"],
            "pagesPerDay": translator["pagesPerDay"],
            "activeOrders": translator["activeOrders"],
            "estimatedDays": estimated_days,
            "score": round(score, 2)
        })

    results.sort(
        key=lambda item: (
            -item["score"],
            item["activeOrders"],
            item["translatorId"]
        )
    )

    for position, translator in enumerate(results, start=1):
        translator["rank"] = position

    return results


if __name__ == "__main__":

    translators = [
        {
            "id": 1,
            "fullName": "Смирнова Елена Викторовна",
            "active": True,
            "available": True,
            "experienceYears": 8,
            "pagesPerDay": 7,
            "activeOrders": 0,
            "languagePairs": [
                {
                    "sourceLanguageId": 1,
                    "targetLanguageId": 2
                }
            ],
            "specializationIds": [1, 2, 3]
        },
        {
            "id": 2,
            "fullName": "Кузнецов Дмитрий Андреевич",
            "active": True,
            "available": True,
            "experienceYears": 10,
            "pagesPerDay": 8,
            "activeOrders": 2,
            "languagePairs": [
                {
                    "sourceLanguageId": 1,
                    "targetLanguageId": 2
                }
            ],
            "specializationIds": [1, 3, 4]
        },
        {
            "id": 3,
            "fullName": "Волкова Анна Сергеевна",
            "active": True,
            "available": True,
            "experienceYears": 3,
            "pagesPerDay": 4,
            "activeOrders": 0,
            "languagePairs": [
                {
                    "sourceLanguageId": 1,
                    "targetLanguageId": 3
                }
            ],
            "specializationIds": [1, 5]
        }
    ]

    result = rank_translators(
        translators=translators,
        source_language_id=1,
        target_language_id=2,
        specialization_id=1,
        page_count=12
    )

    for translator in result:
        print(translator)
