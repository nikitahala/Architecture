import java.io.PrintStream;

public final class Hello {
    private Hello() {}

    public static void printHelloWorld(PrintStream output) {
        output.println(HelloMessage.text());
    }
}
