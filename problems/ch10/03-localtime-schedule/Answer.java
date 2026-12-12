import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        LocalTime time = LocalTime.parse(sc.next());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
        while (sc.hasNextInt()) {
            int minutes = sc.nextInt();
            String title = sc.next();
            LocalTime end = time.plusMinutes(minutes); // time 自体は変わらない
            System.out.println(time.format(fmt) + "-" + end.format(fmt) + " " + title);
            time = end;
        }
        System.out.println("終了: " + time.format(fmt));
    }
}
