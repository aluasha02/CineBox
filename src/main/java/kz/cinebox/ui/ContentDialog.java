package kz.cinebox.ui;

import kz.cinebox.model.*;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.nio.file.Path;
import java.time.Year;
import java.util.*;
import java.util.List;

/** Окно добавления и изменения фильма или сериала (только для администратора). */
class ContentDialog extends JDialog {
    /** Результат: готовый объект и выбранные жанры. */
    record Result(Content content, List<String> genres) {}

    private final Content old;
    private final JComboBox<ContentType> type = new JComboBox<>(ContentType.values());
    private final JTextField title = new JTextField(28);
    private final JSpinner year = Ui.spinner(Year.now().getValue(), 1888, 2100, 1);
    private final JSpinner minutes = Ui.spinner(90, 1, 1000, 5);
    private final JTextArea description = new JTextArea(4, 28);
    private final DefaultListModel<String> genreModel = new DefaultListModel<>();
    private final JList<String> genreList = new JList<>(genreModel);
    private final JTextField newGenre = new JTextField(14);
    private final JLabel posterLabel = Ui.label("не выбран", 13, Font.PLAIN, Ui.MUTED);
    private final JLabel error = Ui.label(" ", 13, Font.PLAIN, Ui.ACCENT);
    private String posterPath;
    private Result result;

    ContentDialog(Frame owner, Content old, List<String> allGenres) {
        super(owner, old == null ? "Новый фильм или сериал" : "Изменить: " + old.getTitle(), true);
        this.old = old;

        allGenres.forEach(genreModel::addElement);
        genreList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        genreList.setVisibleRowCount(5);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);

        if (old != null) fill(old);
        type.addActionListener(e -> minutes.setEnabled(type.getSelectedItem() == ContentType.MOVIE));

        var genreBox = new JPanel(new BorderLayout(0, 4));
        genreBox.add(new JScrollPane(genreList), BorderLayout.CENTER);
        var addGenre = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        addGenre.add(newGenre);
        addGenre.add(Box.createHorizontalStrut(6));
        addGenre.add(Ui.button("Добавить жанр", this::addGenre));
        genreBox.add(addGenre, BorderLayout.SOUTH);

        var posterBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        posterBox.add(Ui.button("Выбрать…", this::choosePoster));
        posterBox.add(Ui.button("Убрать", () -> setPoster(null)));
        posterBox.add(posterLabel);

        var form = Ui.form(
                "Тип", type,
                "Название", title,
                "Год выпуска", year,
                "Длительность, мин", minutes,
                "Описание", new JScrollPane(description),
                "Жанры (Ctrl+клик)", genreBox,
                "Постер", posterBox);
        form.setBorder(Ui.padding(12, 12));

        var buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(Ui.button("Отмена", this::dispose));
        var save = Ui.primary("Сохранить", this::save);
        buttons.add(save);
        var south = new JPanel(new BorderLayout());
        error.setBorder(Ui.padding(0, 16));
        south.add(error, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.EAST);

        add(form, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(owner);
    }

    /** Показать окно; null — если пользователь нажал «Отмена». */
    static Result show(Frame owner, Content old, List<String> allGenres) {
        var d = new ContentDialog(owner, old, allGenres);
        d.setVisible(true);
        return d.result;
    }

    private void fill(Content c) {
        type.setSelectedItem(c.getType());
        type.setEnabled(false);   // тип существующей записи менять нельзя
        title.setText(c.getTitle());
        if (c.getYear() != 0) year.setValue(c.getYear());
        if (c instanceof Movie m) minutes.setValue(m.getMinutes());
        else minutes.setEnabled(false);
        description.setText(c.getDescription());
        for (String g : c.getGenres()) {
            if (!genreModel.contains(g)) genreModel.addElement(g);
            int i = genreModel.indexOf(g);
            genreList.addSelectionInterval(i, i);
        }
        setPoster(c.getPosterPath());
    }

    private void addGenre() {
        String g = newGenre.getText().trim();
        if (g.isEmpty() || g.length() > 50) return;
        if (!genreModel.contains(g)) genreModel.addElement(g);
        int i = genreModel.indexOf(g);
        genreList.addSelectionInterval(i, i);
        newGenre.setText("");
    }

    private void choosePoster() {
        var chooser = new JFileChooser(posterPath == null ? "." : posterPath);
        chooser.setFileFilter(new FileNameExtensionFilter("Изображения (jpg, png, gif)", "jpg", "jpeg", "png", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path file = chooser.getSelectedFile().toPath().toAbsolutePath();
        Path projectDir = Path.of("").toAbsolutePath();
        // если картинка лежит внутри папки проекта, храним короткий относительный путь (например posters/x.jpg)
        setPoster((file.startsWith(projectDir) ? projectDir.relativize(file) : file).toString());
    }

    private void setPoster(String path) {
        posterPath = path;
        posterLabel.setText(path == null ? "не выбран" : Path.of(path).getFileName().toString());
        posterLabel.setToolTipText(path);
    }

    /** Объект модели сам проверяет данные; при ошибке окно остаётся открытым. */
    private void save() {
        try {
            int id = old == null ? 0 : old.getId();
            int y = (Integer) year.getValue();
            Content c = type.getSelectedItem() == ContentType.MOVIE
                    ? new Movie(id, title.getText(), description.getText(), y, (Integer) minutes.getValue())
                    : new Series(id, title.getText(), description.getText(), y);
            c.setPosterPath(posterPath);
            result = new Result(c, genreList.getSelectedValuesList());
            dispose();
        } catch (IllegalArgumentException e) {
            error.setText(e.getMessage());
        }
    }
}
