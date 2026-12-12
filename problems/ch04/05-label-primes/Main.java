import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        StringBuilder sb = new StringBuilder();
        // TODO: ラベル付きの for 文で素数を sb に追加する
        System.out.println(sb.length() == 0 ? "なし" : sb.toString().trim());
    }
}
