import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextInt()) {
            int month = sc.nextInt();
            String season = ""; // TODO: switch 式にする
            System.out.println(month + "月: " + season);
        }
    }
}
