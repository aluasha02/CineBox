package kz.cinebox.model;

/** Зритель: смотрит контент по подписке, каталог менять не может. */
public class Viewer extends User {
    public Viewer(int id, String name) { super(id, name); }

    @Override public Role getRole() { return Role.VIEWER; }
    @Override public boolean canManageCatalog() { return false; }
    @Override public boolean needsSubscription() { return true; }
}
