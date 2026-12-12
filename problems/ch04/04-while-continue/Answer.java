import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int sum = 0;
        int count = 0;
        while (true) {
            int x = sc.nextInt();
            if (x == 0) {
                break;
            }
            if (x < 0) {
                continue;
            }
            sum += x;
            count++;
        }
        System.out.println("合計: " + sum);
        System.out.println("個数: " + count);
    }
}
