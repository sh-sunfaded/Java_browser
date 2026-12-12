import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String s = sc.nextLine();
        String reversed = new StringBuilder(s).reverse().toString();

        System.out.println("文字数: " + s.length());
        System.out.println("大文字: " + s.toUpperCase());
        System.out.println("逆順: " + reversed);
        if (s.equalsIgnoreCase(reversed)) {
            System.out.println("回文です");
        } else {
            System.out.println("回文ではありません");
        }
    }
}
