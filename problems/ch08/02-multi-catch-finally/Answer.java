import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        int[] data = {10, 20, 30, 40, 50};
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextInt()) {
            int i = sc.nextInt();
            int d = sc.nextInt();
            try {
                int result = data[i] / d;
                System.out.println("data[" + i + "] / " + d + " = " + result);
            } catch (ArrayIndexOutOfBoundsException e) {
                System.out.println("添字 " + i + " は範囲外です");
            } catch (ArithmeticException e) {
                System.out.println("0 で割ることはできません");
            } finally {
                System.out.println("-- (" + i + ", " + d + ") 終了");
            }
        }
    }
}
