package kz.cinebox.ui;

import kz.cinebox.model.User;
import kz.cinebox.repository.Db;
import javax.swing.*;
import java.nio.file.Path;

/** Точка входа: тема оформления → подключение к БД → окно входа → главное окно. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Ui.installTheme();
            try {
                var app = AppContext.create(Db.fromFile(Path.of("db.properties")));
                showLogin(app);
            } catch (Exception e) {
                Ui.error(e);
                System.exit(1);
            }
        });
    }

    /** Показать окно входа; после успешного входа открыть каталог. Вызывается и при «Выйти». */
    static void showLogin(AppContext app) {
        User user = LoginDialog.ask(app.auth());
        if (user == null) {
            System.exit(0);
            return;
        }
        new MainFrame(app, user).setVisible(true);
    }
}
