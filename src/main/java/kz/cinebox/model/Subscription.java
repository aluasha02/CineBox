package kz.cinebox.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Подписка пользователя на тариф с датой начала и окончания (неизменяемый объект). */
public record Subscription(Plan plan, LocalDate start, LocalDate end) {

    public Subscription {
        if (plan == null || start == null || end == null)
            throw new IllegalArgumentException("Не заполнены данные подписки");
        if (!end.isAfter(start))
            throw new IllegalArgumentException("Дата окончания должна быть позже даты начала");
    }

    /** Подписка действует с start включительно до end не включительно. */
    public boolean isActive(LocalDate today) {
        return !today.isBefore(start) && today.isBefore(end);
    }

    public long daysLeft(LocalDate today) {
        return Math.max(0, ChronoUnit.DAYS.between(today, end));
    }
}
