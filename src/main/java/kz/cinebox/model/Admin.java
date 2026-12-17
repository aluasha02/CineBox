package kz.cinebox.model;

/** Администратор управляет каталогом и смотрит всё без подписки. */
public class Admin extends User {
    public Admin(int id, String name) { super(id, name); }

    @Override public Role getRole() { return Role.ADMIN; }
    @Override public boolean canManageCatalog() { return true; }
    @Override public boolean needsSubscription() { return false; }
}
