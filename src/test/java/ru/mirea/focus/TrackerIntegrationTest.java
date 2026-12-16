package ru.mirea.focus;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import ru.mirea.focus.core.*;
import ru.mirea.focus.io.*;
import ru.mirea.focus.ui.Desk;
import java.util.*;
import java.time.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import static ru.mirea.focus.core.Task.Action.*;

class TrackerIntegrationTest {
    @TempDir Path temp;
    final Instant now=Instant.parse("2026-12-15T23:59:50Z");
    Clock at(int sec){ return Clock.fixed(now.plusSeconds(sec),ZoneOffset.UTC); }

    @ParameterizedTest @ValueSource(ints={0,1,2,10,60,600,86400})
    void restartAndReport(int gap)throws Exception{
        var store=new Store(temp.resolve("tasks.tsv"));
        var tracker=new Tracker(store,at(0));
        var calls=new AtomicInteger();
        tracker.observe(calls::incrementAndGet);
        tracker.add(Task.create("A","B",1));
        tracker.add(Task.create("C","D",1));
        tracker.change(0,START);
        assertThrows(IllegalStateException.class,()->tracker.change(1,START));
        assertThrows(IllegalArgumentException.class,()->tracker.change(-1,START));
        assertEquals(3,calls.get());
        new Tracker(store,at(20)).change(0,PAUSE);
        new Tracker(store,at(20+gap)).change(0,RESUME);
        new Tracker(store,at(60+gap)).change(0,FINISH);
        var end=LocalDate.now(at(60+gap));
        var r=Report.select(store.load(),end,end,"B","A");
        assertEquals(1,r.breaks());
        assertEquals(60,r.actual());
        assertTrue(Format.CSV.render(r).contains(";60;60;1"));
    }

    @ParameterizedTest @ValueSource(ints={1,2,3,4,5,6,7})
    void uiAndDemo(int shift)throws Exception{
        var clock=at(shift*86400);
        var date=LocalDate.now(clock);
        var store=new Store(temp.resolve("data"));
        store.save(App.demo(date));
        var tracker=new Tracker(store,clock);
        var r=Report.select(tracker.tasks(),date.minusDays(6),date,"Учёба","");
        assertEquals(25200,r.actual());
        assertTrue(r.advice(new Report(List.of())).contains("210 мин"));
        javax.swing.SwingUtilities.invokeAndWait(()->{
            var desk=new Desk(tracker,clock);
            assertEquals(3,desk.getComponentCount());
        });
    }
}
