package kz.cinebox.ui;

import kz.cinebox.model.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.List;

/** Карточка выбранного фильма или сериала: постер, описание, жанры, отзывы. */
class DetailsPanel extends JPanel {
    private static final int POSTER_W = 170, POSTER_H = 250;

    private final JLabel poster = new JLabel("", SwingConstants.CENTER);
    private final JLabel title = Ui.label(" ", 22, Font.BOLD, Ui.DARK);
    private final JLabel meta = Ui.label(" ", 14, Font.PLAIN, Ui.MUTED);
    private final JLabel genres = Ui.label(" ", 14, Font.PLAIN, Ui.DARK);
    private final JLabel rating = Ui.label(" ", 14, Font.BOLD, Ui.ACCENT);
    private final JTextArea description = textArea();
    private final JTextArea reviews = textArea();
    private Content current;

    DetailsPanel() {
        super(new BorderLayout(16, 12));
        setBackground(Color.WHITE);
        setBorder(Ui.padding(16, 16));

        poster.setPreferredSize(new Dimension(POSTER_W, POSTER_H));
        poster.setOpaque(true);
        poster.setBackground(new Color(0xE6E6EC));
        poster.setForeground(Ui.MUTED);
        poster.setBorder(new LineBorder(new Color(0xD0D0D8)));

        var info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        for (var l : List.of(title, meta, genres, rating)) {
            l.setAlignmentX(LEFT_ALIGNMENT);
            l.setBorder(new EmptyBorder(0, 0, 8, 0));
            info.add(l);
        }
        info.add(section("Описание", description));

        var top = new JPanel(new BorderLayout(16, 0));
        top.setOpaque(false);
        top.add(poster, BorderLayout.WEST);
        top.add(info, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(section("Отзывы", new JScrollPane(reviews)), BorderLayout.CENTER);
        clear();
    }

    private static JTextArea textArea() {
        var a = new JTextArea();
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(new Font(Ui.FONT, Font.PLAIN, 14));
        a.setBorder(Ui.padding(4, 4));
        return a;
    }

    private static JPanel section(String name, JComponent body) {
        var p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.add(Ui.label(name, 13, Font.BOLD, Ui.MUTED), BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    void clear() {
        current = null;
        title.setText("Выберите фильм или сериал");
        meta.setText(" ");
        genres.setText(" ");
        rating.setText(" ");
        description.setText("");
        reviews.setText("");
        showPlaceholder("Нет постера");
    }

    /** reviewList == null означает «отзывы ещё загружаются». */
    void show(Content c, List<Review> reviewList) {
        boolean sameContent = current != null && current.getId() == c.getId();
        current = c;
        title.setText(c.getTitle());
        meta.setText(c.getDetails() + (c.getYear() == 0 ? "" : " · " + c.getYear()));
        genres.setText(c.getGenres().isEmpty() ? "Жанры не указаны" : "Жанры: " + String.join(", ", c.getGenres()));
        rating.setText(c.getRating() == 0 ? "Оценок пока нет" : String.format("Рейтинг: %.1f / 10", c.getRating()));
        description.setText(c.getDescription().isEmpty() ? "Описание не добавлено." : c.getDescription());
        if (reviewList == null) reviews.setText("Загрузка…");
        else if (reviewList.isEmpty()) reviews.setText("Отзывов пока нет. Будьте первым!");
        else reviews.setText(String.join("\n\n", reviewList.stream().map(Review::toString).toList()));
        reviews.setCaretPosition(0);
        if (!sameContent) loadPoster(c);
    }

    /** Картинка читается и масштабируется в фоновом потоке. */
    private void loadPoster(Content c) {
        if (c.getPosterPath() == null) {
            showPlaceholder("Нет постера");
            return;
        }
        showPlaceholder("Загрузка…");
        Ui.TASKS.submit(() -> readScaled(new File(c.getPosterPath())), image -> {
            if (current == null || current.getId() != c.getId()) return;   // пользователь уже выбрал другое
            poster.setText("");
            poster.setIcon(new ImageIcon(image));
        }, error -> {
            if (current != null && current.getId() == c.getId()) showPlaceholder("Постер не найден");
        });
    }

    private static Image readScaled(File file) throws IOException {
        BufferedImage source = ImageIO.read(file);
        if (source == null) throw new IOException("Неподдерживаемый формат: " + file);
        double scale = Math.max((double) POSTER_W / source.getWidth(), (double) POSTER_H / source.getHeight());
        int w = (int) Math.round(source.getWidth() * scale), h = (int) Math.round(source.getHeight() * scale);
        var result = new BufferedImage(POSTER_W, POSTER_H, BufferedImage.TYPE_INT_RGB);
        var g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source, (POSTER_W - w) / 2, (POSTER_H - h) / 2, w, h, null);   // заполнить рамку с обрезкой краёв
        g.dispose();
        return result;
    }

    private void showPlaceholder(String text) {
        poster.setIcon(null);
        poster.setText(text);
    }
}
