import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        LocalTime time = LocalTime.parse(sc.next());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
        // TODO
    }
}
