package kz.cinebox.model;

/** Отзыв пользователя о фильме или сериале. */
public record Review(String author, int rating, String comment) {

    @Override public String toString() {
        return author + " — " + rating + "/10" + (comment == null || comment.isBlank() ? "" : ": " + comment);
    }
}
