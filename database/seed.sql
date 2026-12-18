INSERT INTO languages (name, code)
VALUES
    ('Русский', 'ru'),
    ('Английский', 'en'),
    ('Немецкий', 'de'),
    ('Французский', 'fr'),
    ('Испанский', 'es'),
    ('Итальянский', 'it'),
    ('Китайский', 'zh'),
    ('Турецкий', 'tr')
ON CONFLICT (code) DO NOTHING;

INSERT INTO specializations (name, description)
VALUES
    (
        'Общая',
        'Перевод текстов общей тематики'
    ),
    (
        'Юридическая',
        'Перевод договоров и юридических документов'
    ),
    (
        'Техническая',
        'Перевод инструкций и технической документации'
    ),
    (
        'Деловая',
        'Перевод деловой переписки и коммерческих документов'
    ),
    (
        'Личные документы',
        'Перевод паспортов, дипломов и свидетельств'
    )
ON CONFLICT (name) DO NOTHING;


WITH base_rates (language_code, base_price) AS (
    VALUES
        ('en', 650.00),
        ('de', 800.00),
        ('fr', 800.00),
        ('es', 750.00),
        ('it', 750.00),
        ('zh', 1100.00),
        ('tr', 900.00)
),
specialization_rates (specialization_name, multiplier) AS (
    VALUES
        ('Общая', 1.0),
        ('Юридическая', 1.3),
        ('Техническая', 1.4),
        ('Деловая', 1.2),
        ('Личные документы', 1.0)
),
language_pairs AS (
    SELECT
        ru.id AS source_id,
        foreign_lang.id AS target_id,
        br.base_price
    FROM base_rates br
    JOIN languages foreign_lang
        ON foreign_lang.code = br.language_code
    JOIN languages ru
        ON ru.code = 'ru'

    UNION ALL

    SELECT
        foreign_lang.id,
        ru.id,
        br.base_price
    FROM base_rates br
    JOIN languages foreign_lang
        ON foreign_lang.code = br.language_code
    JOIN languages ru
        ON ru.code = 'ru'
)
INSERT INTO tariffs (
    source_language_id,
    target_language_id,
    specialization_id,
    price_per_page,
    urgency_multiplier,
    minimum_price
)
SELECT
    lp.source_id,
    lp.target_id,
    s.id,
    ROUND(lp.base_price * sr.multiplier, 2),
    1.5,
    500.00
FROM language_pairs lp
CROSS JOIN specialization_rates sr
JOIN specializations s
    ON s.name = sr.specialization_name
ON CONFLICT (
    source_language_id,
    target_language_id,
    specialization_id
) DO NOTHING;
