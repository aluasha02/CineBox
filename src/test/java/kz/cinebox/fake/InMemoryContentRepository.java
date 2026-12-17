package kz.cinebox.fake;

import kz.cinebox.model.*;
import kz.cinebox.repository.ContentRepository;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Хранилище в памяти для тестов: сервис проверяется без PostgreSQL. */
public class InMemoryContentRepository implements ContentRepository {
    private final Map<Integer, Content> items = new ConcurrentHashMap<>();
    private final Map<Integer, List<Episode>> episodes = new ConcurrentHashMap<>();
    private final Set<String> genres = new ConcurrentSkipListSet<>();
    private final AtomicInteger ids = new AtomicInteger();

    @Override
    public List<Content> search(String text, String genre) {
        String t = text.toLowerCase();
        return items.values().stream()
                .filter(c -> c.getTitle().toLowerCase().contains(t) || c.getDescription().toLowerCase().contains(t))
                .filter(c -> genre.isEmpty() || c.getGenres().contains(genre))
                .sorted(Comparator.comparing(Content::getTitle))
                .toList();
    }

    @Override
    public Optional<Content> findById(int id) { return Optional.ofNullable(items.get(id)); }

    @Override
    public int save(Content c) {
        int id = c.getId() == 0 ? ids.incrementAndGet() : c.getId();
        Content copy = switch (c) {
            case Movie m -> new Movie(id, m.getTitle(), m.getDescription(), m.getYear(), m.getMinutes());
            case Series s -> new Series(id, s.getTitle(), s.getDescription(), s.getYear(), s.getEpisodeCount());
        };
        copy.setPosterPath(c.getPosterPath());
        if (items.containsKey(id)) copy.setGenres(items.get(id).getGenres());
        items.put(id, copy);
        return id;
    }

    @Override
    public void delete(int id) {
        items.remove(id);
        episodes.remove(id);
    }

    @Override
    public List<Episode> episodes(int seriesId) {
        return List.copyOf(episodes.getOrDefault(seriesId, List.of()));
    }

    @Override
    public void addEpisode(int seriesId, Episode e) {
        episodes.computeIfAbsent(seriesId, k -> new CopyOnWriteArrayList<>())
                .add(new Episode(ids.incrementAndGet(), e.getSeason(), e.getNumber(), e.getTitle(), e.getMinutes()));
    }

    @Override
    public List<String> genres() { return List.copyOf(genres); }

    @Override
    public void setGenres(int contentId, List<String> list) {
        genres.addAll(list);
        items.get(contentId).setGenres(list);
    }
}
