package ru.mirea.focus.io;

import ru.mirea.focus.core.Task;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.time.*;

public record Store(Path file) {
    public List<Task> load() throws IOException {
        if (Files.notExists(file)) return List.of();
        try {
            return Files.readAllLines(file).stream().map(line -> {
                String[] a = line.split("\\t", -1);
                if (a.length != 8) throw new IllegalArgumentException();
                return new Task(a[0], a[1], Integer.parseInt(a[2]), Task.State.valueOf(a[3]),
                    Long.parseLong(a[4]), Integer.parseInt(a[5]), a[6].isEmpty()?null:Instant.parse(a[6]),
                    a[7].isEmpty()?null:LocalDate.parse(a[7]));
            }).toList();
        } catch (RuntimeException e) { throw new IOException("Повреждён файл " + file, e); }
    }

    public void save(List<Task> rows) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path tmp = Files.createTempFile(parent, "focus", ".tmp");
        try {
            Files.write(tmp, rows.stream().map(t -> String.join("\t", t.name(), t.category(),
                ""+t.minutes(), t.state().name(), ""+t.seconds(), ""+t.pauses(),
                t.since()==null?"":t.since().toString(), t.finished()==null?"":t.finished().toString())).toList());
            try { Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
    }
}
