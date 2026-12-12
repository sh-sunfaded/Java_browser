import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextInt()) {
            int month = sc.nextInt();
            String season = switch (month) {
                case 3, 4, 5 -> "春";
                case 6, 7, 8 -> "夏";
                case 9, 10, 11 -> "秋";
                case 12, 1, 2 -> "冬";
                default -> "不正な月";
            };
            System.out.println(month + "月: " + season);
        }
    }
}
