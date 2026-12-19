import re

CHARACTERS_PER_PAGE = 1800


def analyze_text(text: str) -> dict:

    if not isinstance(text, str):
        raise ValueError("Текст должен быть строкой")

    if not text.strip():
        raise ValueError("Текст не должен быть пустым")

    character_count = len(text)

    words = re.findall(
        r"[^\W_]+(?:[-’'][^\W_]+)*",
        text
    )

    word_count = len(words)

    page_count = (
        character_count + CHARACTERS_PER_PAGE - 1
    ) // CHARACTERS_PER_PAGE

    return {
        "characterCount": character_count,
        "wordCount": word_count,
        "pageCount": page_count
    }


if __name__ == "__main__":

    sample_text = "Добро пожаловать в бюро переводов!"

    result = analyze_text(sample_text)

    print(result)
