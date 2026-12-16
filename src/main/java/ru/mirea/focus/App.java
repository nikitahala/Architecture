package ru.mirea.focus;

import ru.mirea.focus.core.*;
import ru.mirea.focus.io.*;
import ru.mirea.focus.ui.Desk;
import java.time.*;
import java.nio.file.*;
import java.util.List;
import javax.swing.*;

public final class App {
    private App() {}
    public static List<Task> demo(LocalDate day) {
        return List.of(new Task("Семинар","Учёба",120,Task.State.DONE,10800,4,null,day.minusDays(2)),
            new Task("Конспект","Учёба",120,Task.State.DONE,14400,3,null,day.minusDays(1)),
            new Task("Бег","Спорт",30,Task.State.DONE,1620,0,null,day),
            new Task("Покупки","Дом",20,Task.State.DONE,900,1,null,day));
    }
    public static void main(String[] args) throws Exception {
        var clock=Clock.systemDefaultZone();
        var today=LocalDate.now(clock);
        var store=new Store(Path.of(System.getProperty("user.home"),".focus","tasks.tsv"));
        if(args.length==0 && !java.awt.GraphicsEnvironment.isHeadless()){
            SwingUtilities.invokeLater(()->{
                try { new Desk(new Tracker(store,clock),clock).open(); }
                catch(Exception e){JOptionPane.showMessageDialog(null,e.getMessage());}
            });
            return;
        }
        if(args.length==0 || args[0].equals("--demo") || args[0].equals("--csv")){
            var report=Report.select(demo(today),today.minusDays(6),today,args.length>1?args[1]:"","");
            if(args.length>0 && args[0].equals("--csv")) System.out.print(Format.CSV.render(report));
            else {
                System.out.println(Format.TEXT.render(report));
                System.out.println(report.advice(new Report(List.of())));
            }
        } else if(args[0].equals("--report") && args.length>=3){
            var r=Report.select(store.load(),LocalDate.parse(args[1]),LocalDate.parse(args[2]),
                args.length>3?args[3]:"",args.length>4?args[4]:"");
            System.out.print(Format.CSV.render(r));
        } else throw new IllegalArgumentException("--demo [категория] | --csv [категория] | --report ОТ ДО [категория] [задача]");
    }
}
