package kz.cinebox.ui;

import kz.cinebox.model.Playable;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.function.IntConsumer;

/**
 * Имитация плеера: 1 секунда реального времени = 1 минута фильма.
 * Swing Timer срабатывает в потоке интерфейса, поэтому прогресс-бар можно менять напрямую.
 */
class PlayerDialog extends JDialog {
    private static final int STEP = 60;   // секунд фильма за один «тик»

    private final Playable item;
    private final JProgressBar bar;
    private final JLabel state = Ui.label("Воспроизведение", 14, Font.PLAIN, Ui.LIGHT_TEXT);
    private final JButton pause;
    private final Timer timer;
    private int sec;

    PlayerDialog(Frame owner, Playable item, int startSec, IntConsumer onClose) {
        super(owner, item.getName(), true);
        this.item = item;
        this.sec = startSec;

        var screen = new JPanel(new GridLayout(2, 1));
        screen.setBackground(Ui.DARK);
        screen.setBorder(Ui.padding(30, 24));
        var name = Ui.label(item.getName(), 22, Font.BOLD, Color.WHITE);
        name.setHorizontalAlignment(SwingConstants.CENTER);
        state.setHorizontalAlignment(SwingConstants.CENTER);
        screen.add(name);
        screen.add(state);

        bar = new JProgressBar(0, item.getDurationSec());
        bar.setStringPainted(true);
        bar.setPreferredSize(new Dimension(0, 26));

        timer = new Timer(1000, e -> tick());
        pause = Ui.button("Пауза", this::togglePause);
        var controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        controls.add(Ui.button("-10 мин", () -> seek(-10 * 60)));
        controls.add(pause);
        controls.add(Ui.button("+10 мин", () -> seek(10 * 60)));
        controls.add(Ui.button("Закрыть", this::dispose));

        var south = new JPanel(new BorderLayout(0, 8));
        south.setBorder(Ui.padding(12, 16));
        south.add(bar, BorderLayout.NORTH);
        south.add(controls, BorderLayout.CENTER);

        add(screen, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                timer.stop();
                onClose.accept(sec);   // сохранить прогресс
            }
        });
        setSize(560, 300);
        setLocationRelativeTo(owner);
        if (startSec > 0) state.setText("Продолжение с " + startSec / 60 + " мин");
        updateBar();
        timer.start();
    }

    private void tick() {
        sec = Math.min(sec + STEP, item.getDurationSec());
        updateBar();
        if (sec >= item.getDurationSec()) {
            timer.stop();
            pause.setEnabled(false);
            state.setText("Просмотр завершён");
        } else {
            state.setText("Воспроизведение (ускорено: 1 секунда = 1 минута)");
        }
    }

    private void togglePause() {
        if (timer.isRunning()) {
            timer.stop();
            pause.setText("Продолжить");
            state.setText("Пауза");
        } else {
            timer.start();
            pause.setText("Пауза");
            state.setText("Воспроизведение");
        }
    }

    private void seek(int delta) {
        sec = Math.max(0, Math.min(sec + delta, item.getDurationSec()));
        updateBar();
    }

    private void updateBar() {
        bar.setValue(sec);
        bar.setString(sec / 60 + " / " + item.getDurationSec() / 60 + " мин");
    }
}
