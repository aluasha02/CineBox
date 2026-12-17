-- CineBox: дополнительные демо-данные (необязательно).
-- Выполнять ПОСЛЕ schema.sql. Повторный запуск ничего не дублирует.
-- psql -U postgres -d cinebox -f demo_data.sql

INSERT INTO genres (name) VALUES ('Детектив'), ('Триллер'), ('Приключения'), ('Анимация'), ('Криминал')
ON CONFLICT (name) DO NOTHING;

UPDATE content SET description = 'Группа исследователей отправляется через червоточину в поисках нового дома для человечества.'
WHERE title = 'Интерстеллар' AND (description IS NULL OR description = '');
UPDATE content SET description = 'Современная версия историй о Шерлоке Холмсе и докторе Ватсоне в Лондоне.'
WHERE title = 'Шерлок' AND (description IS NULL OR description = '');

-- Фильмы: content + movies одним запросом
WITH data(title, description, year, minutes) AS (VALUES
    ('Начало', 'Вор, крадущий идеи из снов, получает задание внедрить мысль в сознание человека.', 2010, 148),
    ('Побег из Шоушенка', 'История банкира, осуждённого за преступление, которого он не совершал.', 1994, 142),
    ('Унесённые призраками', 'Девочка попадает в мир духов и пытается спасти своих родителей.', 2001, 125),
    ('Матрица', 'Хакер узнаёт, что привычный мир — симуляция, созданная машинами.', 1999, 136)
), new_content AS (
    INSERT INTO content (type, title, description, release_year)
    SELECT 'MOVIE', d.title, d.description, d.year FROM data d
    WHERE NOT EXISTS (SELECT 1 FROM content c WHERE c.title = d.title)
    RETURNING id, title
)
INSERT INTO movies (content_id, duration_min)
SELECT n.id, d.minutes FROM new_content n JOIN data d ON d.title = n.title;

-- Сериалы
WITH data(title, description, year) AS (VALUES
    ('Во все тяжкие', 'Учитель химии узнаёт о смертельной болезни и решается на опасный путь.', 2008),
    ('Тьма', 'Исчезновение детей в немецком городке открывает тайну, связанную со временем.', 2017)
), new_content AS (
    INSERT INTO content (type, title, description, release_year)
    SELECT 'SERIES', d.title, d.description, d.year FROM data d
    WHERE NOT EXISTS (SELECT 1 FROM content c WHERE c.title = d.title)
    RETURNING id
)
INSERT INTO series (content_id) SELECT id FROM new_content;

-- Сезоны и серии
INSERT INTO seasons (series_id, number)
SELECT c.id, 1 FROM content c WHERE c.type = 'SERIES' AND c.title IN ('Во все тяжкие', 'Тьма', 'Шерлок')
ON CONFLICT (series_id, number) DO NOTHING;

WITH data(series_title, number, title, minutes) AS (VALUES
    ('Шерлок', 2, 'Слепой банкир', 89),
    ('Шерлок', 3, 'Большая игра', 89),
    ('Во все тяжкие', 1, 'Пилот', 58),
    ('Во все тяжкие', 2, 'Кот в мешке', 48),
    ('Тьма', 1, 'Секреты', 51),
    ('Тьма', 2, 'Ложь', 44)
)
INSERT INTO episodes (season_id, number, title, duration_min)
SELECT s.id, d.number, d.title, d.minutes
FROM data d JOIN content c ON c.title = d.series_title JOIN seasons s ON s.series_id = c.id AND s.number = 1
ON CONFLICT (season_id, number) DO NOTHING;

-- Жанры
WITH data(title, genre) AS (VALUES
    ('Начало', 'Фантастика'), ('Начало', 'Триллер'),
    ('Побег из Шоушенка', 'Драма'),
    ('Унесённые призраками', 'Анимация'), ('Унесённые призраками', 'Приключения'),
    ('Матрица', 'Фантастика'),
    ('Во все тяжкие', 'Криминал'), ('Во все тяжкие', 'Драма'),
    ('Тьма', 'Фантастика'), ('Тьма', 'Триллер'),
    ('Шерлок', 'Детектив')
)
INSERT INTO content_genres (content_id, genre_id)
SELECT c.id, g.id FROM data d JOIN content c ON c.title = d.title JOIN genres g ON g.name = d.genre
ON CONFLICT DO NOTHING;
