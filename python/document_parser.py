from pathlib import Path
from pypdf import PdfReader
from pypdf.errors import PdfReadError

MAX_FILE_SIZE = 10 * 1024 * 1024
MAX_TEXT_LENGTH = 1000000


def extract_pdf_text(file_path: str) -> str:

    path = Path(file_path)

    if not path.is_file():
        raise ValueError("PDF-файл не найден")

    if path.suffix.lower() != ".pdf":
        raise ValueError("Поддерживаются только PDF-файлы")

    if path.stat().st_size > MAX_FILE_SIZE:
        raise ValueError("Размер файла превышает 10 МБ")

    try:
        reader = PdfReader(path)

        if reader.is_encrypted:
            raise ValueError("PDF защищён паролем")

        text_parts = []
        total_length = 0

        for page in reader.pages:

            page_text = page.extract_text() or ""
            page_text = page_text.strip()

            if not page_text:
                continue

            total_length += len(page_text)

            if text_parts:
                total_length += 1

            if total_length > MAX_TEXT_LENGTH:
                raise ValueError(
                    "Текст документа превышает 1000000 символов"
                )

            text_parts.append(page_text)

        text = "\n".join(text_parts)

        if not text.strip():
            raise ValueError(
                "Не удалось извлечь текст. "
                "Документ может содержать только сканы или изображения"
            )

        return text

    except (PdfReadError, OSError) as error:

        raise ValueError(
            "Не удалось прочитать PDF-документ"
        ) from error
