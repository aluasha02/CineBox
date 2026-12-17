package kz.cinebox.model;

/**
 * То, что можно воспроизвести в плеере: фильм или серия сериала.
 * sealed: интерфейс могут реализовать только перечисленные классы,
 * поэтому switch по Playable проверяется компилятором на полноту.
 */
public sealed interface Playable permits Movie, Episode {
    int getId();
    String getName();
    int getDurationSec();
}
