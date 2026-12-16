package ru.mirea.focus.core;

import java.time.*;

// Immutable snapshot. Only the running interval has an open left endpoint.
public record Task(String name, String category, int minutes, State state, long seconds,
                   int pauses, Instant since, LocalDate finished) {
    public enum State { READY, RUNNING, PAUSED, DONE }
    public enum Action { START, PAUSE, RESUME, FINISH }

    public Task {
        name = clean(name);
        category = clean(category);
        if (minutes < 1 || minutes > 1440 || state == null || seconds < 0 || pauses < 0 ||
            (state == State.RUNNING) != (since != null) || (state == State.DONE) != (finished != null))
            throw new IllegalArgumentException("Проверьте план (1–1440 мин) и состояние задачи.");
    }

    private static String clean(String s) {
        if (s == null || s.isBlank() || s.length() > 100 || s.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Введите текст от 1 до 100 знаков без табуляции и переноса.");
        return s.strip();
    }

    public static Task create(String name, String category, int minutes) {
        return new Task(name, category, minutes, State.READY, 0, 0, null, null);
    }

    public long elapsed(Instant now) {
        if (since == null) return seconds;
        if (now.isBefore(since)) throw new IllegalArgumentException("Проверьте системные часы.");
        return seconds + Duration.between(since, now).getSeconds();
    }

    public Task apply(Action action, Instant now, ZoneId zone) {
        State target = switch (action) {
            case START -> state == State.READY ? State.RUNNING : null;
            case PAUSE -> state == State.RUNNING ? State.PAUSED : null;
            case RESUME -> state == State.PAUSED ? State.RUNNING : null;
            case FINISH -> state == State.RUNNING || state == State.PAUSED ? State.DONE : null;
        };
        if (target == null) throw new IllegalStateException("Действие недоступно для выбранной задачи.");
        return new Task(name, category, minutes, target, elapsed(now),
                pauses + (action == Action.PAUSE ? 1 : 0), target == State.RUNNING ? now : null,
                target == State.DONE ? now.atZone(zone).toLocalDate() : null);
    }
}
