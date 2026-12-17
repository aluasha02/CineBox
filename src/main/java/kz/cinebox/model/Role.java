package kz.cinebox.model;

/** Роль пользователя. name() совпадает со значением столбца users.role. */
public enum Role {
    ADMIN("Администратор"),
    VIEWER("Зритель");

    private final String label;

    Role(String label) { this.label = label; }

    public String getLabel() { return label; }
}
