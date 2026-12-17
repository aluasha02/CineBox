package kz.cinebox.repository;

import kz.cinebox.model.*;
import java.util.*;

/** Действия пользователя: избранное, отзывы, прогресс просмотра. */
public interface ActivityRepository {
    void addFavorite(int userId, int contentId);
    void removeFavorite(int userId, int contentId);
    Set<Integer> favorites(int userId);

    void saveReview(int userId, int contentId, int rating, String comment);
    List<Review> reviews(int contentId);

    int progress(int userId, Playable item);
    void saveProgress(int userId, Playable item, int seconds);
}
