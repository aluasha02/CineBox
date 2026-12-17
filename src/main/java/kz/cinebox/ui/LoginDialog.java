package kz.cinebox.ui;

import kz.cinebox.model.User;
import kz.cinebox.service.AuthService;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.Callable;

/** Окно входа и регистрации. */
class LoginDialog extends JDialog {
    private final AuthService auth;
    private final JLabel status = Ui.label(" ", 13, Font.PLAIN, Ui.ACCENT);
    private User result;

    private final JTextField loginName = new JTextField(18);
    private final JPasswordField loginPass = new JPasswordField(18);
    private final JButton loginButton = Ui.primary("Войти", this::login);

    private final JTextField regName = new JTextField(18);
    private final JTextField regEmail = new JTextField(18);
    private final JPasswordField regPass = new JPasswordField(18);
    private final JPasswordField regPass2 = new JPasswordField(18);
    private final JButton regButton = Ui.primary("Создать аккаунт", this::register);

    LoginDialog(AuthService auth) {
        super((Frame) null, "CineBox — вход", true);
        this.auth = auth;

        var header = new JPanel(new GridLayout(2, 1));
        header.setBackground(Ui.DARK);
        header.setBorder(Ui.padding(18, 24));
        header.add(Ui.logo(30));
        header.add(Ui.label("Фильмы и сериалы в одном месте", 14, Font.PLAIN, Ui.LIGHT_TEXT));

        var loginTab = Ui.form("Логин", loginName, "Пароль", loginPass);
        addRow(loginTab, loginButton, null);

        var regTab = Ui.form("Логин", regName, "Email", regEmail, "Пароль", regPass, "Повтор пароля", regPass2);
        addRow(regTab, regButton,
                Ui.label("Первый зарегистрированный пользователь становится администратором", 12, Font.PLAIN, Ui.MUTED));

        var tabs = new JTabbedPane();
        tabs.addTab("Вход", wrap(loginTab));
        tabs.addTab("Регистрация", wrap(regTab));
        tabs.addChangeListener(e -> status.setText(" "));
        // Enter в последнем поле нажимает кнопку
        loginName.addActionListener(e -> login());
        loginPass.addActionListener(e -> login());
        regPass2.addActionListener(e -> register());

        status.setBorder(Ui.padding(0, 24));
        var south = new JPanel(new BorderLayout());
        south.setBorder(Ui.padding(0, 0));
        south.add(status);
        south.setPreferredSize(new Dimension(0, 34));

        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setMinimumSize(new Dimension(460, getHeight()));
        setLocationRelativeTo(null);
    }

    /** Показывает окно и ждёт: возвращает вошедшего пользователя или null, если окно закрыли. */
    static User ask(AuthService auth) {
        var dialog = new LoginDialog(auth);
        dialog.setVisible(true);   // модальное окно: метод продолжится после закрытия
        return dialog.result;
    }

    private static void addRow(JPanel form, JButton button, JComponent hint) {
        var c = new GridBagConstraints();
        c.gridx = 0; c.gridwidth = 2; c.gridy = 10;
        c.insets = new Insets(10, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(button, c);
        if (hint != null) {
            c.gridy = 11;
            c.insets = new Insets(4, 5, 0, 5);
            form.add(hint, c);
        }
    }

    private static JPanel wrap(JPanel inner) {
        var p = new JPanel(new BorderLayout());
        p.setBorder(Ui.padding(14, 20));
        p.add(inner, BorderLayout.NORTH);
        return p;
    }

    private void login() {
        submit(() -> auth.login(loginName.getText(), new String(loginPass.getPassword())));
    }

    private void register() {
        if (!new String(regPass.getPassword()).equals(new String(regPass2.getPassword()))) {
            status.setText("Пароли не совпадают");
            return;
        }
        submit(() -> auth.register(regName.getText(), regEmail.getText(), new String(regPass.getPassword())));
    }

    /** Запрос к БД идёт в фоновом потоке, кнопки на это время отключаются. */
    private void submit(Callable<User> action) {
        setBusy(true);
        status.setText("Подключение…");
        Ui.TASKS.submit(action, user -> {
            result = user;
            dispose();
        }, error -> {
            setBusy(false);
            status.setText(Ui.message(error));
        });
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        regButton.setEnabled(!busy);
        setCursor(busy ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }
}
