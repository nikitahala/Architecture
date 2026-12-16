package ru.mirea.focus;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

class AppTest {
    @ParameterizedTest
    @CsvSource({"--demo,Учёба,210 мин","--demo,Дом,900 с","--demo,Спорт,1620 с",
        "--demo,Нет,Нет завершённых","--csv,Учёба,Семинар","--csv,Дом,Покупки","--csv,Спорт,Бег"})
    void cli(String mode,String filter,String expected)throws Exception {
        var old=System.out;
        var bytes=new ByteArrayOutputStream();
        try(var stream=new PrintStream(bytes,true,StandardCharsets.UTF_8)){
            System.setOut(stream);
            App.main(new String[]{mode,filter});
        } finally {System.setOut(old);}
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains(expected));
    }
}
