import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < a.length; i++) {
            a[i] = sc.nextInt();
        }
        int max = a[0];
        int min = a[0];
        int sum = 0;
        for (int x : a) {
            if (x > max) max = x;
            if (x < min) min = x;
            sum += x;
        }
        System.out.println("最大: " + max);
        System.out.println("最小: " + min);
        System.out.println("合計: " + sum);
        System.out.printf("平均: %.2f%n", (double) sum / a.length);
    }
}
