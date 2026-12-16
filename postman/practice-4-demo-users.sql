-- Practice 4: Authentication and authorization
-- Local demonstration database only.
-- Do not use these demonstration credentials in production.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO users (
    email,
    password,
    first_name,
    last_name,
    created_at
)
VALUES
    (
        'admin@library.com',
        crypt('password123', gen_salt('bf', 10)),
        'Администратор',
        'Системы',
        NOW()
    ),
    (
        'user@library.com',
        crypt('password123', gen_salt('bf', 10)),
        'Пользователь',
        'Иванов',
        NOW()
    )
    ON CONFLICT (email) DO NOTHING;