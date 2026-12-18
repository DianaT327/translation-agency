CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL
        CHECK (role IN ('MANAGER', 'CLIENT', 'TRANSLATOR')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX idx_users_email_lower
    ON users (LOWER(email));

CREATE TABLE clients (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE
        REFERENCES users(id) ON DELETE RESTRICT,
    last_name VARCHAR(100) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    middle_name VARCHAR(100),
    phone VARCHAR(30),
    client_type VARCHAR(20) NOT NULL
        CHECK (client_type IN ('INDIVIDUAL', 'LEGAL_ENTITY')),
    organization_name VARCHAR(255),
    inn VARCHAR(12),
    CHECK (
        client_type <> 'LEGAL_ENTITY'
        OR (
            organization_name IS NOT NULL
            AND LENGTH(TRIM(organization_name)) > 0
        )
    )
);

CREATE TABLE translators (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE
        REFERENCES users(id) ON DELETE RESTRICT,
    last_name VARCHAR(100) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    middle_name VARCHAR(100),
    phone VARCHAR(30),
    experience_years INTEGER NOT NULL DEFAULT 0
        CHECK (experience_years >= 0),
    pages_per_day NUMERIC(6, 2) NOT NULL DEFAULT 5
        CHECK (pages_per_day > 0),
    is_available BOOLEAN NOT NULL DEFAULT TRUE
);


CREATE TABLE languages (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    code VARCHAR(10) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE specializations (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE translator_language_pairs (
    translator_id BIGINT NOT NULL
        REFERENCES translators(id) ON DELETE CASCADE,
    source_language_id BIGINT NOT NULL
        REFERENCES languages(id) ON DELETE RESTRICT,
    target_language_id BIGINT NOT NULL
        REFERENCES languages(id) ON DELETE RESTRICT,
    PRIMARY KEY (
        translator_id,
        source_language_id,
        target_language_id
    ),
    CHECK (source_language_id <> target_language_id)
);

CREATE TABLE translator_specializations (
    translator_id BIGINT NOT NULL
        REFERENCES translators(id) ON DELETE CASCADE,
    specialization_id BIGINT NOT NULL
        REFERENCES specializations(id) ON DELETE RESTRICT,
    PRIMARY KEY (translator_id, specialization_id)
);

CREATE TABLE tariffs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    source_language_id BIGINT NOT NULL
        REFERENCES languages(id) ON DELETE RESTRICT,
    target_language_id BIGINT NOT NULL
        REFERENCES languages(id) ON DELETE RESTRICT,
    specialization_id BIGINT NOT NULL
        REFERENCES specializations(id) ON DELETE RESTRICT,
    price_per_page NUMERIC(10, 2) NOT NULL
        CHECK (price_per_page > 0),
    urgency_multiplier NUMERIC(5, 2) NOT NULL DEFAULT 1.5
        CHECK (urgency_multiplier >= 1),
    minimum_price NUMERIC(10, 2) NOT NULL DEFAULT 0
        CHECK (minimum_price >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (
        source_language_id,
        target_language_id,
        specialization_id
    ),
    CHECK (source_language_id <> target_language_id)
);


CREATE TABLE orders (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    client_id BIGINT NOT NULL
        REFERENCES clients(id) ON DELETE RESTRICT,
    manager_id BIGINT
        REFERENCES users(id) ON DELETE RESTRICT,
    translator_id BIGINT
        REFERENCES translators(id) ON DELETE RESTRICT,
    title VARCHAR(255) NOT NULL,
    source_language_id BIGINT NOT NULL
        REFERENCES languages(id) ON DELETE RESTRICT,
    target_language_id BIGINT NOT NULL
        REFERENCES languages(id) ON DELETE RESTRICT,
    specialization_id BIGINT NOT NULL
        REFERENCES specializations(id) ON DELETE RESTRICT,
    tariff_id BIGINT
        REFERENCES tariffs(id) ON DELETE RESTRICT,
    source_text TEXT,
    client_comment TEXT,
    character_count INTEGER
        CHECK (character_count >= 0),
    word_count INTEGER
        CHECK (word_count >= 0),
    page_count INTEGER
        CHECK (page_count > 0),
    is_urgent BOOLEAN NOT NULL DEFAULT FALSE,
    desired_deadline DATE,
    agreed_deadline DATE,
    total_price NUMERIC(12, 2)
        CHECK (total_price > 0),
    translator_reward NUMERIC(12, 2)
        CHECK (translator_reward >= 0),
    status VARCHAR(30) NOT NULL DEFAULT 'NEW'
        CHECK (status IN (
            'NEW',
            'AWAITING_APPROVAL',
            'APPROVED',
            'AWAITING_TRANSLATOR',
            'IN_PROGRESS',
            'UNDER_REVIEW',
            'REVISION_REQUIRED',
            'AWAITING_PAYMENT',
            'READY_FOR_DOWNLOAD',
            'COMPLETED',
            'CANCELLED'
        )),
    review_comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,
    CHECK (source_language_id <> target_language_id),
    CHECK (translator_reward <= total_price)
);

CREATE TABLE order_offers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL
        REFERENCES orders(id) ON DELETE RESTRICT,
    translator_id BIGINT NOT NULL
        REFERENCES translators(id) ON DELETE RESTRICT,
    manager_id BIGINT NOT NULL
        REFERENCES users(id) ON DELETE RESTRICT,
    offered_reward NUMERIC(12, 2) NOT NULL
        CHECK (offered_reward >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN (
            'PENDING',
            'ACCEPTED',
            'REJECTED',
            'CANCELLED'
        )),
    response_comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX idx_order_offers_active
    ON order_offers (order_id)
    WHERE status IN ('PENDING', 'ACCEPTED');

CREATE TABLE order_status_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL
        REFERENCES orders(id) ON DELETE RESTRICT,
    old_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    changed_by BIGINT NOT NULL
        REFERENCES users(id) ON DELETE RESTRICT,
    comment TEXT,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_documents (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL
        REFERENCES orders(id) ON DELETE RESTRICT,
    uploaded_by BIGINT NOT NULL
        REFERENCES users(id) ON DELETE RESTRICT,
    document_type VARCHAR(20) NOT NULL
        CHECK (document_type IN (
            'SOURCE',
            'TRANSLATION'
        )),
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL UNIQUE,
    file_path VARCHAR(500) NOT NULL UNIQUE,
    content_type VARCHAR(150),
    file_size BIGINT NOT NULL
        CHECK (file_size > 0),
    version_number INTEGER NOT NULL DEFAULT 1
        CHECK (version_number > 0),
    uploaded_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE payments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE
        REFERENCES orders(id) ON DELETE RESTRICT,
    client_id BIGINT NOT NULL
        REFERENCES clients(id) ON DELETE RESTRICT,
    amount NUMERIC(12, 2) NOT NULL
        CHECK (amount > 0),
    transaction_number UUID NOT NULL UNIQUE
        DEFAULT gen_random_uuid(),
    payment_method VARCHAR(20) NOT NULL
        DEFAULT 'SIMULATED'
        CHECK (payment_method = 'SIMULATED'),
    paid_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_orders_client
    ON orders (client_id);

CREATE INDEX idx_orders_translator
    ON orders (translator_id);

CREATE INDEX idx_orders_status
    ON orders (status);

CREATE INDEX idx_orders_deadline
    ON orders (agreed_deadline);

CREATE INDEX idx_orders_created_at
    ON orders (created_at DESC);

CREATE INDEX idx_offers_translator_status
    ON order_offers (translator_id, status);

CREATE INDEX idx_offers_order
    ON order_offers (order_id);

CREATE INDEX idx_translator_language_pair
    ON translator_language_pairs (
        source_language_id,
        target_language_id
    );

CREATE INDEX idx_translator_specialization
    ON translator_specializations (specialization_id);

CREATE INDEX idx_history_order_date
    ON order_status_history (order_id, changed_at DESC);

CREATE INDEX idx_documents_order_type
    ON order_documents (
        order_id,
        document_type,
        version_number DESC
    );

CREATE INDEX idx_payments_client
    ON payments (client_id);

CREATE INDEX idx_payments_paid_at
    ON payments (paid_at);