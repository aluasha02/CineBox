package kz.cinebox.fake;

import kz.cinebox.model.*;
import kz.cinebox.repository.ActivityRepository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Избранное, отзывы и прогресс в памяти для тестов. */
public class InMemoryActivityRepository implements ActivityRepository {
    private final Map<Integer, Set<Integer>> favorites = new ConcurrentHashMap<>();
    private final Map<Integer, Map<Integer, Review>> reviews = new ConcurrentHashMap<>();
    private final Map<String, Integer> progress = new ConcurrentHashMap<>();

    @Override
    public void addFavorite(int userId, int contentId) {
        favorites.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(contentId);
    }

    @Override
    public void removeFavorite(int userId, int contentId) {
        var set = favorites.get(userId);
        if (set != null) set.remove(contentId);
    }

    @Override
    public Set<Integer> favorites(int userId) { return Set.copyOf(favorites.getOrDefault(userId, Set.of())); }

    @Override
    public void saveReview(int userId, int contentId, int rating, String comment) {
        reviews.computeIfAbsent(contentId, k -> new ConcurrentHashMap<>())
                .put(userId, new Review("user" + userId, rating, comment));
    }

    @Override
    public List<Review> reviews(int contentId) {
        return List.copyOf(reviews.getOrDefault(contentId, Map.of()).values());
    }

    private static String key(int userId, Playable item) {
        return userId + ":" + item.getClass().getSimpleName() + ":" + item.getId();
    }

    @Override
    public int progress(int userId, Playable item) { return progress.getOrDefault(key(userId, item), 0); }

    @Override
    public void saveProgress(int userId, Playable item, int seconds) { progress.put(key(userId, item), seconds); }
}
