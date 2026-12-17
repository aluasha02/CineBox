package kz.cinebox.service;

/** Действие запрещено: нет прав администратора или нет подходящей подписки. */
public class AccessDeniedException extends RuntimeException {
    public AccessDeniedException(String message) { super(message); }
}
