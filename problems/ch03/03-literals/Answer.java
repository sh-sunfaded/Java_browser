import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        System.out.println("10進数: " + n);
        System.out.println("2進数: 0b" + Integer.toBinaryString(n));
        System.out.println("8進数: " + (n == 0 ? "0" : "0" + Integer.toOctalString(n)));
        System.out.println("16進数: 0x" + Integer.toHexString(n));
    }
}
