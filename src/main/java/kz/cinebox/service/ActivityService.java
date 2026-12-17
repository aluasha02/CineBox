package kz.cinebox.service;

import kz.cinebox.model.*;
import kz.cinebox.repository.ActivityRepository;
import java.util.*;

/** Избранное, отзывы и прогресс просмотра. */
public class ActivityService {
    private final ActivityRepository repo;

    public ActivityService(ActivityRepository repo) { this.repo = repo; }

    public Set<Integer> favorites(User user) { return repo.favorites(user.getId()); }

    /** Добавляет в избранное или убирает оттуда. Возвращает новое состояние. */
    public boolean toggleFavorite(User user, Content content) {
        if (repo.favorites(user.getId()).contains(content.getId())) {
            repo.removeFavorite(user.getId(), content.getId());
            return false;
        }
        repo.addFavorite(user.getId(), content.getId());
        return true;
    }

    public void review(User user, Content content, int rating, String comment) {
        if (rating < 1 || rating > 10)
            throw new IllegalArgumentException("Оценка должна быть от 1 до 10");
        String text = comment == null ? "" : comment.trim();
        if (text.length() > 1000)
            throw new IllegalArgumentException("Комментарий длиннее 1000 символов");
        repo.saveReview(user.getId(), content.getId(), rating, text);
    }

    public List<Review> reviews(Content content) { return repo.reviews(content.getId()); }

    /** С какой секунды продолжить. Если досмотрено до конца, начинаем сначала. */
    public int resumePosition(User user, Playable item) {
        int sec = repo.progress(user.getId(), item);
        return sec >= item.getDurationSec() ? 0 : sec;
    }

    public void saveProgress(User user, Playable item, int seconds) {
        int sec = Math.max(0, Math.min(seconds, item.getDurationSec()));
        repo.saveProgress(user.getId(), item, sec);
    }
}
