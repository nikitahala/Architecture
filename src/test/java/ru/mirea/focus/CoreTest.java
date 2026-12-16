package ru.mirea.focus;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import ru.mirea.focus.core.*;
import ru.mirea.focus.io.*;
import java.util.*;
import java.time.*;
import java.nio.file.*;
import java.io.IOException;
import static ru.mirea.focus.core.Task.Action.*;
import static ru.mirea.focus.core.Task.State.*;

class CoreTest {
    @TempDir Path temp;
    final Instant now=Instant.parse("2026-12-15T23:59:59Z");
    final ZoneId utc=ZoneOffset.UTC;
    final LocalDate day=LocalDate.of(2026,12,16);

    @ParameterizedTest @ValueSource(ints={-1,0,1,2,60,1440,1441})
    void planBounds(int n){
        if(n<1||n>1440)assertThrows(IllegalArgumentException.class,()->Task.create("A","B",n));
        else assertEquals(n,Task.create(" A ","B",n).minutes());
    }

    @ParameterizedTest @ValueSource(strings={""," ","\t","x\ny","A","Учёба","x;y"})
    void names(String name){
        if(name.isBlank()||name.contains("\n")) {
            assertThrows(IllegalArgumentException.class,()->Task.create(name,"B",1));
            assertThrows(IllegalArgumentException.class,()->Task.create("A",name,1));
        } else assertEquals(name,Task.create(name,"B",1).name());
    }

    @ParameterizedTest @ValueSource(longs={-1,0,1,2,60,3600,86401})
    void interval(long delta){
        Task t=Task.create("A","B",1).apply(START,now,utc);
        Instant end=now.plusSeconds(delta);
        if(delta<0)assertThrows(IllegalArgumentException.class,()->t.elapsed(end));
        else {
            assertEquals(delta,t.elapsed(end));
            Task paused=t.apply(PAUSE,end,utc);
            assertEquals(delta,paused.elapsed(end.plusSeconds(600)));
            assertEquals(1,paused.pauses());
            assertEquals(end.atZone(utc).toLocalDate(),paused.apply(FINISH,end,utc).finished());
        }
    }

    @ParameterizedTest @CsvSource({"READY,START,RUNNING","READY,PAUSE,X","READY,RESUME,X","READY,FINISH,X",
        "RUNNING,START,X","RUNNING,PAUSE,PAUSED","RUNNING,RESUME,X","RUNNING,FINISH,DONE",
        "PAUSED,START,X","PAUSED,PAUSE,X","PAUSED,RESUME,RUNNING","PAUSED,FINISH,DONE",
        "DONE,START,X","DONE,PAUSE,X","DONE,RESUME,X","DONE,FINISH,X"})
    void transitions(Task.State state,Task.Action action,String result){
        Task t=new Task("A","B",1,state,0,0,state==RUNNING?now:null,state==DONE?day:null);
        if(result.equals("X"))assertThrows(IllegalStateException.class,()->t.apply(action,now,utc));
        else assertEquals(result,t.apply(action,now,utc).state().name());
    }

    @ParameterizedTest @CsvSource({"0,0,'','',2","-2,0,'','',4","-2,-1,учёба,'',2","-2,0,Дом,Бег,0",
        "-2,0,'',Бег,1","1,3,'','',0","2,1,'','',-1","-2,0,Учёба,Конспект,1"})
    void select(int a,int b,String c,String n,int size){
        var all=new ArrayList<>(App.demo(day));
        all.add(Task.create("Бег","Спорт",10));
        if(size<0)assertThrows(IllegalArgumentException.class,()->Report.select(all,day.plusDays(a),day.plusDays(b),c,n));
        else assertEquals(size,Report.select(all,day.plusDays(a),day.plusDays(b),c,n).rows().size());
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,3,4,7,30})
    void totalsAndFormats(int n) throws Exception {
        var t=new Task("a;\"б","А",2,DONE,125,3,null,day);
        var rows=Collections.nCopies(n,t);
        var report=new Report(rows);
        assertEquals(120*n,report.plan());
        assertEquals(125*n,report.actual());
        assertEquals(3*n,report.breaks());
        assertTrue(Format.TEXT.render(report).contains("Факт: "+125*n+" с"));
        String csv=Format.CSV.render(report);
        assertEquals(n+1,csv.lines().count());
        if(n>0)assertTrue(csv.contains("\"a;\"\"б\";120;125;3"));
        var store=new Store(temp.resolve("sub/data.tsv"));
        assertTrue(store.load().isEmpty());
        store.save(rows);
        assertEquals(rows,store.load());
        store.save(List.of());
        assertTrue(store.load().isEmpty());
    }

    @ParameterizedTest @CsvSource({"60,0,План соблюдён","61,0,Увеличьте","120,3,Частые","90,1,меньше",
        "75,2,столько же","65,4,больше","180,5,3 мин"})
    void advice(int seconds,int pauses,String fragment){
        var r=new Report(List.of(new Task("A","B",1,DONE,seconds,pauses,null,day)));
        var prior=new Report(List.of(new Task("A","B",1,DONE,60,2,null,day.minusDays(1))));
        assertTrue(r.advice(prior).contains(fragment));
        assertTrue(r.advice(new Report(List.of())).contains("Нет базы"));
        assertTrue(new Report(List.of()).advice(r).contains("Нет завершённых"));
    }

    @ParameterizedTest @ValueSource(strings={"bad","a\tb","\t","x\tY\t0\tREADY\t0\t0\t\t",
        "x\tY\t1\tRUNNING\t0\t0\t\t","x\tY\t1\tDONE\t0\t0\t\t","x\tY\t1\tBAD\t0\t0\t\t"})
    void corrupted(String line)throws Exception{
        var store=new Store(temp.resolve("data"));
        Files.writeString(store.file(),line);
        assertThrows(IOException.class,store::load);
        assertEquals(line,Files.readString(store.file()));
    }
}
