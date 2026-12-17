package kz.cinebox.ui;

import kz.cinebox.util.TaskRunner;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Общие настройки и вспомогательные методы интерфейса. */
final class Ui {
    private Ui() {}

    static final Color ACCENT = new Color(0xC62828);
    static final Color DARK = new Color(0x1F1F2B);
    static final Color LIGHT_TEXT = new Color(0xB8B8C8);
    static final Color MUTED = new Color(0x6B6B7B);
    static final Color PANEL = new Color(0xF5F5F8);
    static final String FONT = pickFont("Segoe UI", "Arial", "DejaVu Sans");

    /** 4 фоновых потока; результат возвращается в поток интерфейса (EDT). */
    static final TaskRunner TASKS = new TaskRunner(4, SwingUtilities::invokeLater);

    static void installTheme() {
        try {
            for (var info : UIManager.getInstalledLookAndFeels())
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            // тема не обязательна: остаётся стандартная
        }
        UIManager.put("defaultFont", new Font(FONT, Font.PLAIN, 14));
        UIManager.put("control", PANEL);
        UIManager.put("nimbusBase", new Color(0x3C3C4C));
        UIManager.put("nimbusFocus", new Color(0xE57373));
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("nimbusSelection", ACCENT);
        UIManager.put("nimbusOrange", ACCENT);   // цвет полосы прогресса
    }

    private static String pickFont(String... names) {
        var available = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        return Arrays.stream(names).filter(available::contains).findFirst().orElse(Font.SANS_SERIF);
    }

    /** Выполнить задачу в фоне, результат передать в done (в потоке интерфейса). Ошибка — окно с сообщением. */
    static <T> void async(Callable<T> task, Consumer<T> done) {
        TASKS.submit(task, done, Ui::error);
    }

    /** То же, но без результата. */
    static void run(Callable<?> task, Runnable after) {
        TASKS.submit(task, x -> after.run(), Ui::error);
    }

    static String message(Throwable e) {
        while (e.getCause() != null && e.getMessage() == null) e = e.getCause();
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    static void error(Throwable e) {
        JOptionPane.showMessageDialog(activeWindow(), message(e), "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    static void info(Component parent, String text) {
        JOptionPane.showMessageDialog(parent, text, "CineBox", JOptionPane.INFORMATION_MESSAGE);
    }

    static boolean confirm(Component parent, String text) {
        return JOptionPane.showConfirmDialog(parent, text, "Подтверждение",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    static Window activeWindow() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
    }

    /** Форма «подпись — поле» в две колонки. Аргументы: подпись, компонент, подпись, компонент… */
    static JPanel form(Object... pairs) {
        var panel = new JPanel(new GridBagLayout());
        var c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        for (int i = 0; i < pairs.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            c.anchor = GridBagConstraints.NORTHWEST;
            panel.add(new JLabel(pairs[i] + ":"), c);
            c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
            panel.add((Component) pairs[i + 1], c);
        }
        return panel;
    }

    /** Показать форму с кнопками OK / Отмена. */
    static boolean showForm(Component parent, String title, JPanel form) {
        return JOptionPane.showConfirmDialog(parent, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    static JButton button(String text, Runnable action) {
        var b = new JButton(text);
        b.addActionListener(e -> action.run());
        b.setFocusPainted(false);
        return b;
    }

    /** Главная кнопка экрана (красная). */
    static JButton primary(String text, Runnable action) {
        var b = button(text, action);
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        return b;
    }

    static JLabel label(String text, float size, int style, Color color) {
        var l = new JLabel(text);
        l.setFont(new Font(FONT, style, Math.round(size)));
        l.setForeground(color);
        return l;
    }

    static JLabel logo(float size) {
        return label("CineBox", size, Font.BOLD, ACCENT);
    }

    static EmptyBorder padding(int v, int h) {
        return new EmptyBorder(v, h, v, h);
    }

    static JSpinner spinner(int value, int min, int max, int step) {
        var s = new JSpinner(new SpinnerNumberModel(value, min, max, step));
        s.setEditor(new JSpinner.NumberEditor(s, "#"));   // без пробелов-разделителей: 2014, а не 2 014
        return s;
    }
}
