import ru.mirea.focus.App;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import java.nio.file.Files;

// Runs against the packaged application with an empty, isolated user directory.
public class DesktopCheck {
    static <T> List<T> find(Container root,Class<T> type){
        List<T> result=new ArrayList<>();
        for(Component c:root.getComponents()){
            if(type.isInstance(c))result.add(type.cast(c));
            if(c instanceof Container child)result.addAll(find(child,type));
        }
        return result;
    }
    static void click(JFrame window,String name){
        find(window,JButton.class).stream().filter(b->name.equals(b.getText())).findFirst().orElseThrow().doClick();
    }
    public static void main(String[] args)throws Exception{
        System.setProperty("user.home",Files.createTempDirectory("focus-check").toString());
        App.main(new String[0]);
        SwingUtilities.invokeAndWait(()->{
            JFrame f=(JFrame)java.util.Arrays.stream(Frame.getFrames()).filter(w->w.isShowing() && "Фокус".equals(w.getTitle())).findFirst().orElseThrow();
            var fields=find(f,JTextField.class);
            var table=find(f,JTable.class).getFirst();
            for(int i=1;i<=7;i++){
                fields.getFirst().setText("Проверка "+i);
                click(f,"Добавить");
                click(f,"Старт");
                click(f,"Пауза");
                click(f,"Продолжить");
                click(f,"Завершить");
                click(f,"Показать");
                if(table.getRowCount()!=i || !"Завершена".equals(table.getValueAt(i-1,3)) ||
                    !Integer.valueOf(1).equals(table.getValueAt(i-1,5)))throw new AssertionError(i);
            }
            System.out.println("Desktop OK: "+table.getRowCount()+" completed tasks, 1 pause each");
            f.dispose();
        });
        System.exit(0);
    }
}
