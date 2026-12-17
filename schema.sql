-- CineBox: схема БД (PostgreSQL)
-- Запуск: createdb cinebox && psql -d cinebox -f schema.sql

CREATE TABLE users (
    id            SERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(10)  NOT NULL DEFAULT 'VIEWER' CHECK (role IN ('VIEWER','ADMIN')),
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE subscriptions (
    id         SERIAL PRIMARY KEY,
    user_id    INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    plan       VARCHAR(10) NOT NULL CHECK (plan IN ('BASIC','PREMIUM')),
    start_date DATE NOT NULL,
    end_date   DATE NOT NULL CHECK (end_date > start_date)
);

-- Общие поля фильмов и сериалов
CREATE TABLE content (
    id           SERIAL PRIMARY KEY,
    type         VARCHAR(10)  NOT NULL CHECK (type IN ('MOVIE','SERIES')),
    title        VARCHAR(200) NOT NULL,
    description  TEXT,
    release_year INT CHECK (release_year >= 1888),
    poster_path  VARCHAR(255),
    UNIQUE (id, type)
);

CREATE TABLE movies (
    content_id   INT PRIMARY KEY,
    type         VARCHAR(10) NOT NULL DEFAULT 'MOVIE' CHECK (type = 'MOVIE'),
    duration_min INT NOT NULL CHECK (duration_min > 0),
    FOREIGN KEY (content_id, type) REFERENCES content(id, type) ON DELETE CASCADE
);

CREATE TABLE series (
    content_id INT PRIMARY KEY,
    type       VARCHAR(10) NOT NULL DEFAULT 'SERIES' CHECK (type = 'SERIES'),
    FOREIGN KEY (content_id, type) REFERENCES content(id, type) ON DELETE CASCADE
);

CREATE TABLE seasons (
    id        SERIAL PRIMARY KEY,
    series_id INT NOT NULL REFERENCES series(content_id) ON DELETE CASCADE,
    number    INT NOT NULL CHECK (number > 0),
    UNIQUE (series_id, number)
);

CREATE TABLE episodes (
    id           SERIAL PRIMARY KEY,
    season_id    INT NOT NULL REFERENCES seasons(id) ON DELETE CASCADE,
    number       INT NOT NULL CHECK (number > 0),
    title        VARCHAR(200) NOT NULL,
    duration_min INT NOT NULL CHECK (duration_min > 0),
    UNIQUE (season_id, number)
);

CREATE TABLE genres (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE content_genres (
    content_id INT NOT NULL REFERENCES content(id) ON DELETE CASCADE,
    genre_id   INT NOT NULL REFERENCES genres(id) ON DELETE CASCADE,
    PRIMARY KEY (content_id, genre_id)
);

CREATE TABLE favorites (
    user_id    INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content_id INT NOT NULL REFERENCES content(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, content_id)
);

CREATE TABLE reviews (
    id         SERIAL PRIMARY KEY,
    user_id    INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content_id INT NOT NULL REFERENCES content(id) ON DELETE CASCADE,
    rating     INT NOT NULL CHECK (rating BETWEEN 1 AND 10),
    comment    TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, content_id)
);

-- Прогресс относится либо к фильму, либо к серии
CREATE TABLE watch_history (
    id           SERIAL PRIMARY KEY,
    user_id      INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    movie_id     INT REFERENCES movies(content_id) ON DELETE CASCADE,
    episode_id   INT REFERENCES episodes(id) ON DELETE CASCADE,
    progress_sec INT NOT NULL DEFAULT 0 CHECK (progress_sec >= 0),
    watched_at   TIMESTAMP NOT NULL DEFAULT NOW(),
    CHECK ((movie_id IS NULL) <> (episode_id IS NULL)),
    UNIQUE (user_id, movie_id),
    UNIQUE (user_id, episode_id)
);

-- Тестовые данные
INSERT INTO genres (name) VALUES ('Драма'), ('Фантастика'), ('Комедия');

INSERT INTO content (type, title, release_year) VALUES
    ('MOVIE',  'Интерстеллар', 2014),
    ('SERIES', 'Шерлок', 2010);

INSERT INTO movies (content_id, duration_min) VALUES (1, 169);
INSERT INTO series (content_id) VALUES (2);
INSERT INTO seasons (series_id, number) VALUES (2, 1);
INSERT INTO episodes (season_id, number, title, duration_min) VALUES
    (1, 1, 'Этюд в розовых тонах', 88);
INSERT INTO content_genres (content_id, genre_id) VALUES (1, 2), (1, 1), (2, 1);
