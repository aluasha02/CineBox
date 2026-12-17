package kz.cinebox.ui;

import kz.cinebox.model.*;
import kz.cinebox.service.AccessDeniedException;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/** Главное окно: каталог, карточка выбранного контента и действия. */
class MainFrame extends JFrame {
    private static final String ALL_GENRES = "Все жанры";

    private final AppContext app;
    private final User user;

    private final ContentTableModel model = new ContentTableModel();
    private final JTable table = new JTable(model);
    private final DetailsPanel details = new DetailsPanel();
    private final JTextField search = new JTextField(22);
    private final JComboBox<String> genre = new JComboBox<>(new String[]{ALL_GENRES});
    private final JCheckBox onlyFavorites = new JCheckBox("Только избранное");
    private final JLabel planLabel = Ui.label(" ", 13, Font.PLAIN, Ui.LIGHT_TEXT);
    private final JLabel statusLabel = Ui.label(" ", 13, Font.PLAIN, Ui.MUTED);

    private final JButton watchButton = Ui.primary("Смотреть", () -> selected().ifPresent(this::play));
    private final JButton favoriteButton = Ui.button("В избранное", () -> selected().ifPresent(this::toggleFavorite));
    private final JButton reviewButton = Ui.button("Оставить отзыв", () -> selected().ifPresent(this::review));
    private final JButton editButton = Ui.button("Изменить", () -> selected().ifPresent(this::edit));
    private final JButton episodeButton = Ui.button("Добавить серию", () -> selected().ifPresent(this::addEpisode));
    private final JButton deleteButton = Ui.button("Удалить", () -> selected().ifPresent(this::delete));

    MainFrame(AppContext app, User user) {
        super("CineBox — " + user.getName());
        this.app = app;
        this.user = user;

        var north = new JPanel(new BorderLayout());
        north.add(header(), BorderLayout.NORTH);
        north.add(filters(), BorderLayout.SOUTH);

        setupTable();
        var split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(table), details);
        split.setResizeWeight(0.55);
        split.setDividerLocation(600);
        split.setBorder(null);

        add(north, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(actions(), BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 720);
        setMinimumSize(new Dimension(1000, 560));
        setLocationRelativeTo(null);

        updateButtons();
        refreshPlan();
        reloadGenres();
        reload();
    }

    // ---------- построение окна ----------

    private JPanel header() {
        var p = new JPanel(new BorderLayout());
        p.setBackground(Ui.DARK);
        p.setBorder(Ui.padding(10, 18));
        p.add(Ui.logo(26), BorderLayout.WEST);

        var right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        var who = new JPanel(new GridLayout(2, 1));
        who.setOpaque(false);
        who.add(Ui.label(user.getName() + " · " + user.getRole().getLabel(), 14, Font.BOLD, Color.WHITE));
        who.add(planLabel);
        right.add(who);
        if (user.needsSubscription()) right.add(Ui.button("Подписка", this::openSubscription));
        right.add(Ui.button("Выйти", this::logout));
        p.add(right, BorderLayout.EAST);
        return p;
    }

    private JPanel filters() {
        var p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        p.setBorder(Ui.padding(2, 10));
        p.add(new JLabel("Поиск:"));
        p.add(search);
        p.add(new JLabel("Жанр:"));
        genre.setPrototypeDisplayValue("Научная фантастика");
        p.add(genre);
        p.add(onlyFavorites);
        p.add(Ui.button("Сбросить", () -> {
            search.setText("");
            genre.setSelectedIndex(0);
            onlyFavorites.setSelected(false);
            reload();
        }));

        // поиск запускается через 300 мс после последнего нажатия клавиши
        var debounce = new javax.swing.Timer(300, e -> reload());
        debounce.setRepeats(false);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { debounce.restart(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { debounce.restart(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { debounce.restart(); }
        });
        genre.addActionListener(e -> reload());
        onlyFavorites.addActionListener(e -> reload());
        return p;
    }

    private void setupTable() {
        table.setRowHeight(30);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        var widths = new int[]{220, 80, 60, 170, 70, 80};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        // 0 в рейтинге и годе показываем как «—»
        var zeroAsDash = new DefaultTableCellRenderer() {
            @Override protected void setValue(Object v) {
                setHorizontalAlignment(CENTER);
                if (v instanceof Double d) setText(d == 0 ? "—" : String.format("%.1f", d));
                else if (v instanceof Integer i) setText(i == 0 ? "—" : String.valueOf(i));
                else super.setValue(v);
            }
        };
        table.setDefaultRenderer(Double.class, zeroAsDash);
        table.setDefaultRenderer(Integer.class, zeroAsDash);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onSelect();
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) selected().ifPresent(MainFrame.this::play);
            }
        });
    }

    private JPanel actions() {
        var left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.add(watchButton);
        left.add(favoriteButton);
        left.add(reviewButton);
        left.add(statusLabel);

        var right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        if (user.canManageCatalog()) {   // кнопки администратора
            right.add(Ui.button("Добавить", () -> edit(null)));
            right.add(editButton);
            right.add(episodeButton);
            right.add(deleteButton);
        }
        var p = new JPanel(new BorderLayout());
        p.setBorder(Ui.padding(10, 10));
        p.add(left, BorderLayout.WEST);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    // ---------- загрузка данных ----------

    private record Page(List<Content> items, Set<Integer> favorites) {}

    private void reload() {
        String text = search.getText();
        String g = ALL_GENRES.equals(genre.getSelectedItem()) ? "" : (String) genre.getSelectedItem();
        boolean favOnly = onlyFavorites.isSelected();
        int keepId = selected().map(Content::getId).orElse(-1);

        Ui.async(() -> {
            var favorites = app.activity().favorites(user);
            var items = app.catalog().search(text, g);
            if (favOnly) items = items.stream().filter(c -> favorites.contains(c.getId())).toList();
            return new Page(items, favorites);
        }, page -> {
            model.setData(page.items(), page.favorites());
            statusLabel.setText("Найдено: " + page.items().size());
            int row = model.indexOf(keepId);
            if (row >= 0) {
                int view = table.convertRowIndexToView(row);
                table.setRowSelectionInterval(view, view);
            } else {
                details.clear();
            }
            onSelect();
        });
    }

    private void reloadGenres() {
        Ui.async(() -> app.catalog().genres(), list -> {
            Object current = genre.getSelectedItem();
            var listeners = genre.getActionListeners();
            for (var l : listeners) genre.removeActionListener(l);   // не запускать поиск при заполнении списка
            genre.removeAllItems();
            genre.addItem(ALL_GENRES);
            list.forEach(genre::addItem);
            genre.setSelectedItem(list.contains(current) ? current : ALL_GENRES);
            for (var l : listeners) genre.addActionListener(l);
        });
    }

    private void refreshPlan() {
        if (!user.needsSubscription()) {
            planLabel.setText("Полный доступ без подписки");
            return;
        }
        Ui.async(() -> app.subscriptions().active(user), active -> planLabel.setText(active
                .map(s -> "Тариф «" + s.plan().getLabel() + "» до " + SubscriptionDialog.DATE.format(s.end()))
                .orElse("Нет подписки")));
    }

    private Optional<Content> selected() {
        int row = table.getSelectedRow();
        return row < 0 ? Optional.empty() : Optional.of(model.get(table.convertRowIndexToModel(row)));
    }

    private void onSelect() {
        updateButtons();
        selected().ifPresent(c -> {
            details.show(c, null);
            Ui.async(() -> app.activity().reviews(c), reviews -> {
                if (selected().map(Content::getId).orElse(-1) == c.getId()) details.show(c, reviews);
            });
        });
    }

    private void updateButtons() {
        var c = selected();
        boolean any = c.isPresent();
        for (var b : List.of(watchButton, favoriteButton, reviewButton, editButton, deleteButton)) b.setEnabled(any);
        episodeButton.setEnabled(c.filter(x -> x instanceof Series).isPresent());
        favoriteButton.setText(c.filter(model::isFavorite).isPresent() ? "Убрать из избранного" : "В избранное");
    }

    // ---------- действия пользователя ----------

    private void play(Content c) {
        // проверка подписки и загрузка серий — в фоне
        Ui.TASKS.submit(() -> {
            app.subscriptions().checkCanWatch(user, c);
            return app.catalog().playables(c);
        }, items -> {
            if (items.isEmpty()) {
                Ui.info(this, "У сериала пока нет серий.");
                return;
            }
            Playable item = items.size() == 1 ? items.get(0) : (Playable) JOptionPane.showInputDialog(this,
                    "Выберите серию:", c.getTitle(), JOptionPane.PLAIN_MESSAGE, null, items.toArray(), items.get(0));
            if (item == null) return;
            Ui.async(() -> app.activity().resumePosition(user, item), start ->
                    new PlayerDialog(this, item, start, sec ->
                            Ui.run(() -> { app.activity().saveProgress(user, item, sec); return null; }, () -> {}))
                            .setVisible(true));
        }, error -> {
            if (error instanceof AccessDeniedException && user.needsSubscription()
                    && Ui.confirm(this, error.getMessage() + "\n\nОткрыть выбор тарифа?")) openSubscription();
            else if (!(error instanceof AccessDeniedException)) Ui.error(error);
        });
    }

    private void toggleFavorite(Content c) {
        Ui.run(() -> app.activity().toggleFavorite(user, c), this::reload);
    }

    private void review(Content c) {
        var rating = Ui.spinner(8, 1, 10, 1);
        var comment = new JTextArea(4, 30);
        comment.setLineWrap(true);
        comment.setWrapStyleWord(true);
        if (!Ui.showForm(this, "Отзыв: " + c.getTitle(), Ui.form("Оценка (1–10)", rating, "Комментарий", new JScrollPane(comment))))
            return;
        Ui.run(() -> {
            app.activity().review(user, c, (Integer) rating.getValue(), comment.getText());
            return null;
        }, this::reload);
    }

    private void edit(Content old) {
        Ui.async(() -> app.catalog().genres(), genres -> {
            var result = ContentDialog.show(this, old, genres);
            if (result == null) return;
            Ui.run(() -> app.catalog().save(user, result.content(), result.genres()), () -> {
                reloadGenres();
                reload();
            });
        });
    }

    private void addEpisode(Content c) {
        if (!(c instanceof Series s)) return;
        var season = Ui.spinner(1, 1, 100, 1);
        var number = Ui.spinner(s.getEpisodeCount() + 1, 1, 1000, 1);
        var title = new JTextField(24);
        var minutes = Ui.spinner(45, 1, 600, 5);
        if (!Ui.showForm(this, "Новая серия: " + c.getTitle(),
                Ui.form("Сезон", season, "Номер серии", number, "Название", title, "Длительность, мин", minutes)))
            return;
        try {
            var episode = new Episode(0, (Integer) season.getValue(), (Integer) number.getValue(),
                    title.getText(), (Integer) minutes.getValue());
            Ui.run(() -> {
                app.catalog().addEpisode(user, c, episode);
                return null;
            }, this::reload);
        } catch (IllegalArgumentException e) {
            Ui.error(e);
        }
    }

    private void delete(Content c) {
        if (!Ui.confirm(this, "Удалить «" + c.getTitle() + "»?\nВместе с ним удалятся отзывы, избранное и история просмотра."))
            return;
        Ui.run(() -> {
            app.catalog().delete(user, c);
            return null;
        }, this::reload);
    }

    private void openSubscription() {
        new SubscriptionDialog(this, app.subscriptions(), user, this::refreshPlan).setVisible(true);
    }

    private void logout() {
        dispose();
        Main.showLogin(app);
    }
}
