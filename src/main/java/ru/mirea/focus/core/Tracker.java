package ru.mirea.focus.core;

import ru.mirea.focus.io.Store;
import java.io.IOException;
import java.time.Clock;
import java.util.*;

public final class Tracker {
    private final Store store;
    private final Clock clock;
    private List<Task> tasks;
    private final List<Runnable> listeners = new ArrayList<>();

    public Tracker(Store store, Clock clock) throws IOException {
        this.store = store;
        this.clock = clock;
        tasks = store.load();
    }

    public List<Task> tasks() { return tasks; }
    public void observe(Runnable listener) { listeners.add(listener); }

    public void add(Task task) throws IOException {
        if (task.state() != Task.State.READY) throw new IllegalArgumentException("Нужна новая задача.");
        var copy = new ArrayList<>(tasks);
        copy.add(task);
        commit(copy);
    }

    public void change(int index, Task.Action action) throws IOException {
        if (index < 0 || index >= tasks.size()) throw new IllegalArgumentException("Выберите задачу.");
        var copy = new ArrayList<>(tasks);
        var next = tasks.get(index).apply(action, clock.instant(), clock.getZone());
        if (next.state() == Task.State.RUNNING && tasks.stream().anyMatch(t -> t.state()==Task.State.RUNNING))
            throw new IllegalStateException("Сначала приостановите активную задачу.");
        copy.set(index, next);
        commit(copy);
    }

    private void commit(List<Task> next) throws IOException {
        store.save(next);
        tasks = List.copyOf(next);
        listeners.forEach(Runnable::run);
    }
}
