package kz.cinebox.ui;

import kz.cinebox.model.Content;
import javax.swing.table.AbstractTableModel;
import java.util.*;

/** Данные для таблицы каталога: одна строка = один фильм или сериал. */
class ContentTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {"Название", "Тип", "Год", "Жанры", "Рейтинг", "Избранное"};
    private static final Class<?>[] TYPES = {String.class, String.class, Integer.class, String.class, Double.class, Boolean.class};

    private final List<Content> rows = new ArrayList<>();
    private Set<Integer> favorites = Set.of();

    void setData(List<Content> data, Set<Integer> favoriteIds) {
        rows.clear();
        rows.addAll(data);
        favorites = favoriteIds;
        fireTableDataChanged();
    }

    Content get(int modelRow) { return rows.get(modelRow); }

    /** Номер строки по id контента или -1. */
    int indexOf(int contentId) {
        for (int i = 0; i < rows.size(); i++)
            if (rows.get(i).getId() == contentId) return i;
        return -1;
    }

    boolean isFavorite(Content c) { return favorites.contains(c.getId()); }

    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return COLUMNS.length; }
    @Override public String getColumnName(int col) { return COLUMNS[col]; }
    @Override public Class<?> getColumnClass(int col) { return TYPES[col]; }

    @Override
    public Object getValueAt(int row, int col) {
        Content c = rows.get(row);
        return switch (col) {
            case 0 -> c.getTitle();
            case 1 -> c.getType().getLabel();
            case 2 -> c.getYear();
            case 3 -> String.join(", ", c.getGenres());
            case 4 -> c.getRating();
            case 5 -> favorites.contains(c.getId());
            default -> null;
        };
    }
}
