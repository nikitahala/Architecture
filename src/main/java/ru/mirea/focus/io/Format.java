package ru.mirea.focus.io;

import ru.mirea.focus.core.Report;
import java.util.stream.Collectors;

public enum Format {
    TEXT {
        public String render(Report r) {
            return "Задач: " + r.rows().size() + "   |   План: " + r.plan() + " с   |   Факт: " +
                r.actual() + " с   |   Пауз: " + r.breaks();
        }
    },
    CSV {
        public String render(Report r) {
            return "\uFEFFДата;Категория;Задача;План_с;Факт_с;Пауз\r\n" +
                r.rows().stream().map(t -> t.finished() + ";" + cell(t.category()) + ";" + cell(t.name())
                    + ";" + t.minutes()*60 + ";" + t.seconds() + ";" + t.pauses() + "\r\n")
                    .collect(Collectors.joining());
        }
    };
    public abstract String render(Report report);
    private static String cell(String s) {
        return "\"" + ("=+-@".indexOf(s.charAt(0)) >= 0 ? "'" : "") + s.replace("\"", "\"\"") + "\"";
    }
}
