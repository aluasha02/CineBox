package kz.cinebox.ui;

import kz.cinebox.model.*;
import kz.cinebox.service.SubscriptionService;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;

/** Окно выбора тарифа. Оплата учебная: деньги не списываются. */
class SubscriptionDialog extends JDialog {
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final SubscriptionService subscriptions;
    private final User user;
    private final Runnable onChange;
    private final JLabel status = Ui.label("Загрузка…", 15, Font.PLAIN, Ui.DARK);

    SubscriptionDialog(Frame owner, SubscriptionService subscriptions, User user, Runnable onChange) {
        super(owner, "Подписка", true);
        this.subscriptions = subscriptions;
        this.user = user;
        this.onChange = onChange;

        var cards = new JPanel(new GridLayout(1, 0, 14, 0));
        cards.setBorder(Ui.padding(4, 16));
        for (Plan plan : Plan.values()) cards.add(card(plan));

        status.setBorder(Ui.padding(16, 16));
        var bottom = new JPanel(new BorderLayout());
        bottom.add(Ui.label("  Учебный проект: оплата не производится", 12, Font.PLAIN, Ui.MUTED), BorderLayout.WEST);
        var close = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        close.add(Ui.button("Закрыть", this::dispose));
        bottom.add(close, BorderLayout.EAST);

        add(status, BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(owner);
        refresh();
    }

    private JPanel card(Plan plan) {
        var p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(new LineBorder(plan == Plan.PREMIUM ? Ui.ACCENT : new Color(0xD0D0D8), 2, true),
                Ui.padding(16, 22)));
        p.add(Ui.label(plan.getLabel(), 22, Font.BOLD, plan == Plan.PREMIUM ? Ui.ACCENT : Ui.DARK));
        p.add(Box.createVerticalStrut(6));
        p.add(Ui.label(plan.getPriceKzt() + " тг / " + Plan.DAYS + " дней", 16, Font.BOLD, Ui.DARK));
        p.add(Box.createVerticalStrut(6));
        p.add(Ui.label(plan.getDescription(), 14, Font.PLAIN, Ui.MUTED));
        p.add(Box.createVerticalStrut(14));
        p.add(Ui.primary("Оформить", () -> buy(plan)));
        return p;
    }

    private void refresh() {
        Ui.async(() -> subscriptions.active(user), active -> status.setText(active
                .map(s -> "Сейчас: «" + s.plan().getLabel() + "» до " + DATE.format(s.end())
                        + " (осталось дней: " + s.daysLeft(subscriptions.today()) + ")")
                .orElse("Сейчас у вас нет подписки. Выберите тариф:")));
    }

    private void buy(Plan plan) {
        if (!Ui.confirm(this, "Оформить тариф «" + plan.getLabel() + "» за " + plan.getPriceKzt() + " тг?"))
            return;
        Ui.async(() -> subscriptions.subscribe(user, plan), s -> {
            Ui.info(this, "Тариф «" + s.plan().getLabel() + "» действует до " + DATE.format(s.end()));
            refresh();
            onChange.run();
        });
    }
}
