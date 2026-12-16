package ru.mirea.focus.ui;

import ru.mirea.focus.core.*;
import ru.mirea.focus.io.Format;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.nio.file.*;
import java.util.List;

public final class Desk extends JPanel {
    private final Tracker tracker;
    private final Clock clock;
    private final JTextField name=new JTextField(16), category=new JTextField("Учёба",10),
        plan=new JTextField("45",4), from=new JTextField(10), to=new JTextField(10),
        byCategory=new JTextField(9), byTask=new JTextField(10);
    private final DefaultTableModel model=new DefaultTableModel(
        new String[]{"Задача","Категория","План, мин","Состояние","Факт, с","Пауз","Дата итога"},0) {
        public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable table=new JTable(model);
    private final JLabel status=new JLabel(" "), total=new JLabel();
    private final JTextArea tips=new JTextArea(3,60);
    private final JPanel bars=new JPanel(new GridLayout(0,1,0,3));
    private TrayIcon tray;
    private Task warned;

    public Desk(Tracker tracker, Clock clock) {
        super(new BorderLayout(8,8));
        this.tracker=tracker;
        this.clock=clock;
        var today=LocalDate.now(clock);
        from.setText(today.minusDays(6).toString());
        to.setText(today.toString());
        setBorder(BorderFactory.createEmptyBorder(15,18,15,18));
        var top=column();
        var title=new JLabel("ФОКУС    /    Персональный тайм-трекер");
        title.setFont(new Font("SansSerif",Font.BOLD,22));
        title.setForeground(new Color(25,62,107));
        top.add(row(title));
        top.add(row("Задача",name,"Категория",category,"Минуты",plan,button("Добавить",()->{
            tracker.add(Task.create(name.getText(),category.getText(),Integer.parseInt(plan.getText().strip())));
            int last=model.getRowCount()-1;
            table.setRowSelectionInterval(last,last);
            name.setText("");
        })));
        JPanel controls=row();
        for (Task.Action a:Task.Action.values())
            controls.add(button(List.of("Старт","Пауза","Продолжить","Завершить").get(a.ordinal()),
                ()->tracker.change(table.getSelectedRow(),a)));
        controls.add(status);
        top.add(controls);
        add(top,BorderLayout.NORTH);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowGrid(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(180);
        add(new JScrollPane(table));
        var bottom=column();
        bottom.add(row("Отчёт с",from,"по",to,"Категория",byCategory,"Задача",byTask,
            button("Показать",this::refresh),button("CSV",()->{
                Report report=refresh();
                var chooser=new JFileChooser();
                chooser.setSelectedFile(new java.io.File("focus.csv"));
                if(chooser.showSaveDialog(this)==JFileChooser.APPROVE_OPTION)
                    Files.writeString(chooser.getSelectedFile().toPath(),Format.CSV.render(report),StandardOpenOption.CREATE_NEW);
            })));
        total.setFont(new Font("SansSerif",Font.BOLD,15));
        bottom.add(row(total,"  •  Синий — план, зелёный — факт (мин)"));
        var scroll=new JScrollPane(bars);
        scroll.setPreferredSize(new Dimension(900,130));
        bottom.add(scroll);
        tips.setLineWrap(true); tips.setWrapStyleWord(true); tips.setEditable(false);
        tips.setBorder(BorderFactory.createEmptyBorder(8,10,8,10));
        bottom.add(tips);
        add(bottom,BorderLayout.SOUTH);
        tracker.observe(this::reload);
        reload();
    }

    private interface Command { void execute() throws Exception; }
    private JButton button(String text,Command action) {
        var b=new JButton(text);
        b.addActionListener(e->{try{action.execute();}
            catch(Exception ex){JOptionPane.showMessageDialog(this,ex instanceof NumberFormatException?
                "План задаётся целым числом минут.":ex.getMessage(),"Проверка данных",JOptionPane.WARNING_MESSAGE);}});
        return b;
    }
    private JPanel column(){
        var p=new JPanel(); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS)); return p;
    }
    private JPanel row(Object... items){
        var p=new JPanel(new FlowLayout(FlowLayout.LEFT,7,5));
        for(Object o:items)p.add(o instanceof Component c?c:new JLabel(o.toString()));
        return p;
    }
    private void reload(){
        int index=table.getSelectedRow();
        model.setRowCount(0);
        for(Task t:tracker.tasks()) model.addRow(new Object[]{t.name(),t.category(),t.minutes(),
            List.of("Готова","В работе","Пауза","Завершена").get(t.state().ordinal()),
            t.seconds(),t.pauses(),t.finished()});
        if(index>=0)table.setRowSelectionInterval(index,index);
        try{ refresh(); } catch(RuntimeException e){tips.setText(e.getMessage());}
        tick();
    }
    private Report refresh(){
        var start=LocalDate.parse(from.getText().strip());
        var end=LocalDate.parse(to.getText().strip());
        String cat=byCategory.getText(), label=byTask.getText();
        Report current=Report.select(tracker.tasks(),start,end,cat,label);
        Report previous=Report.select(tracker.tasks(),start.minusDays(ChronoUnit.DAYS.between(start,end)+1),
            start.minusDays(1),cat,label);
        total.setText(Format.TEXT.render(current));
        tips.setText(current.advice(previous));
        bars.removeAll();
        long max=Math.max(1,Math.max(current.plan(),current.actual()));
        for(String c:current.rows().stream().map(Task::category).distinct().sorted().toList()){
            var group=new Report(current.rows().stream().filter(t->t.category().equals(c)).toList());
            var line=new JPanel(new GridLayout(1,3,8,0));
            line.add(new JLabel("  "+c+"   •   пауз: "+group.breaks()));
            for(long value:new long[]{group.plan(),group.actual()}){
                var bar=new JProgressBar(0,1000);
                bar.setValue((int)(1000.0*value/max));
                bar.setStringPainted(true); bar.setString(String.format("%.1f",value/60.0));
                bar.setForeground(line.getComponentCount()==1?new Color(66,108,177):new Color(28,139,112));
                line.add(bar);
            }
            bars.add(line);
        }
        bars.revalidate(); bars.repaint();
        return current;
    }
    private void tick(){
        status.setText("Нет активного таймера");
        for(int i=0;i<tracker.tasks().size();i++){
            Task t=tracker.tasks().get(i);
            if(t.state()!=Task.State.RUNNING)continue;
            try {
                long seconds=t.elapsed(clock.instant()), left=t.minutes()*60L-seconds;
                model.setValueAt(seconds,i,4);
                status.setText(left>0?"Осталось "+left+" с":"План исчерпан • +"+(-left)+" с");
                if(left<=Math.min(300,t.minutes()*6) && warned!=t){
                    warned=t;
                    Toolkit.getDefaultToolkit().beep();
                    if(tray!=null)tray.displayMessage(t.name(),status.getText(),TrayIcon.MessageType.INFO);
                    else if(isShowing())JOptionPane.showMessageDialog(this,t.name()+" • "+status.getText());
                }
            }catch(IllegalArgumentException ex){status.setText(ex.getMessage());}
        }
    }
    public void open(){
        JFrame frame=new JFrame("Фокус");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(this);
        frame.setSize(1050,720);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        if(SystemTray.isSupported()){
            BufferedImage icon=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
            var g=icon.createGraphics();g.setColor(new Color(25,62,107));g.fillOval(0,0,32,32);
            g.setColor(Color.WHITE);g.drawString("F",12,20);g.dispose();
            var candidate=new TrayIcon(icon,"Фокус");candidate.setImageAutoSize(true);
            candidate.addActionListener(e->{frame.setState(Frame.NORMAL);frame.toFront();});
            try{SystemTray.getSystemTray().add(candidate);tray=candidate;}catch(AWTException ignored){}
        }
        new Timer(1000,e->tick()).start();
    }
}
