package kz.cinebox.repository;

import kz.cinebox.model.*;
import java.util.*;

/** Хранилище фильмов, сериалов, серий и жанров. Сервисы зависят от интерфейса, а не от JDBC. */
public interface ContentRepository {
    /** Поиск по названию или описанию; genre = "" означает «все жанры». */
    List<Content> search(String text, String genre);
    Optional<Content> findById(int id);
    /** Сохраняет новую запись (id = 0) или обновляет существующую. Возвращает id. */
    int save(Content content);
    void delete(int id);

    List<Episode> episodes(int seriesId);
    void addEpisode(int seriesId, Episode episode);

    List<String> genres();
    void setGenres(int contentId, List<String> genres);
}
