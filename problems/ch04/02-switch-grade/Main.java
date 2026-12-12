import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        for (int i = 0; i < n; i++) {
            int score = sc.nextInt();
            String grade;
            // TODO: switch 文で grade を決める
            grade = "?";
            System.out.println(score + "点: " + grade);
        }
    }
}
