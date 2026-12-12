import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        StringBuilder sb = new StringBuilder();
        outer:
        for (int i = 2; i <= n; i++) {
            for (int j = 2; j * j <= i; j++) {
                if (i % j == 0) {
                    continue outer; // 割り切れたので次の i へ
                }
            }
            sb.append(i).append(" ");
        }
        System.out.println(sb.length() == 0 ? "なし" : sb.toString().trim());
    }
}
