package kz.cinebox.service;

import kz.cinebox.model.*;
import kz.cinebox.repository.ContentRepository;
import java.util.*;

/** Каталог: поиск для всех, изменение только для пользователей с правом canManageCatalog(). */
public class CatalogService {
    private final ContentRepository repo;

    public CatalogService(ContentRepository repo) { this.repo = repo; }

    public List<Content> search(String text, String genre) {
        return repo.search(text == null ? "" : text.trim(), genre == null ? "" : genre);
    }

    public Optional<Content> find(int id) { return repo.findById(id); }

    public List<String> genres() { return repo.genres(); }

    /** Что можно воспроизвести: сам фильм или список серий сериала. */
    public List<Playable> playables(Content content) {
        return switch (content) {
            case Movie m -> List.of(m);
            case Series s -> List.copyOf(repo.episodes(s.getId()));
        };
    }

    /** Создать или изменить фильм/сериал вместе с жанрами. Возвращает id. */
    public int save(User actor, Content content, Collection<String> genres) {
        requireAdmin(actor);
        var clean = new ArrayList<String>(new TreeSet<>(genres.stream()
                .map(String::trim).filter(g -> !g.isEmpty()).toList()));   // без пустых и повторов
        int id = repo.save(content);
        repo.setGenres(id, clean);
        return id;
    }

    public void delete(User actor, Content content) {
        requireAdmin(actor);
        repo.delete(content.getId());
    }

    public void addEpisode(User actor, Content content, Episode episode) {
        requireAdmin(actor);
        if (!(content instanceof Series))
            throw new IllegalArgumentException("Серии можно добавлять только к сериалу");
        boolean exists = repo.episodes(content.getId()).stream()
                .anyMatch(e -> e.getSeason() == episode.getSeason() && e.getNumber() == episode.getNumber());
        if (exists)
            throw new IllegalArgumentException("Серия S" + episode.getSeason() + "E" + episode.getNumber() + " уже есть");
        repo.addEpisode(content.getId(), episode);
    }

    private static void requireAdmin(User actor) {
        if (actor == null || !actor.canManageCatalog())
            throw new AccessDeniedException("Изменять каталог может только администратор");
    }
}
