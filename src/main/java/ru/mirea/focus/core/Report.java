package ru.mirea.focus.core;

import java.time.LocalDate;
import java.util.List;

public record Report(List<Task> rows) {
    public Report { rows = List.copyOf(rows); }

    public static Report select(List<Task> all, LocalDate from, LocalDate to, String category, String task) {
        if (from.isAfter(to)) throw new IllegalArgumentException("Начало периода позже конца.");
        return new Report(all.stream().filter(t -> t.finished() != null &&
            !t.finished().isBefore(from) && !t.finished().isAfter(to) &&
            (category.isBlank() || t.category().equalsIgnoreCase(category.strip())) &&
            (task.isBlank() || t.name().equalsIgnoreCase(task.strip()))).toList());
    }

    public long plan() { return rows.stream().mapToLong(t -> t.minutes() * 60L).sum(); }
    public long actual() { return rows.stream().mapToLong(Task::seconds).sum(); }
    public int breaks() { return rows.stream().mapToInt(Task::pauses).sum(); }

    public String advice(Report previous) {
        if (rows.isEmpty()) return "Нет завершённых задач за период.";
        long late = rows.stream().filter(t -> t.seconds() > t.minutes() * 60L).count();
        String result = "Сверх плана: " + late + " из " + rows.size() + ". ";
        if (late == rows.size())
            result += "Увеличьте план до " + (long)Math.ceil(actual() / (60.0 * rows.size())) + " мин в среднем. ";
        else if (late > 0) result += "Пересмотрите оценки самых длинных задач. ";
        else result += "План соблюдён. ";
        if (breaks() >= 3 * rows.size()) result += "Частые паузы. Попробуйте короткие блоки работы. ";
        if (previous.rows.isEmpty()) return result + "Нет базы для сравнения.";
        long difference = (long)breaks() * previous.rows.size() - (long)previous.breaks() * rows.size();
        return result + "Пауз на задачу " + (difference < 0 ? "меньше" : difference > 0 ? "больше" : "столько же")
            + ", чем в предыдущем периоде.";
    }
}
