package kz.cinebox.model;

/**
 * Пользователь. Конкретное поведение задают наследники Admin и Viewer (полиморфизм):
 * программа не проверяет роль через if, а спрашивает у объекта, что ему можно.
 */
public abstract class User {
    private final int id;
    private final String name;

    protected User(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() { return id; }
    public String getName() { return name; }

    public abstract Role getRole();
    /** Может ли пользователь добавлять, менять и удалять контент. */
    public abstract boolean canManageCatalog();
    /** Нужна ли пользователю подписка для просмотра. */
    public abstract boolean needsSubscription();

    /** Фабричный метод: создаёт нужный подкласс по роли из БД. */
    public static User of(int id, String name, Role role) {
        return switch (role) {
            case ADMIN -> new Admin(id, name);
            case VIEWER -> new Viewer(id, name);
        };
    }

    @Override public String toString() { return name + " (" + getRole().getLabel() + ")"; }
}
