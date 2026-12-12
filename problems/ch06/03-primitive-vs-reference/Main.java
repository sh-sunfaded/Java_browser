import java.util.Arrays;
import java.util.Scanner;

public class Main {
    static void addOne(int x) {
        // TODO
    }

    static void addOneAll(int[] a) {
        // TODO
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = sc.nextInt();

        int first = a[0];
        System.out.println("addOne 前: " + first);
        addOne(first);
        System.out.println("addOne 後: " + first);

        System.out.println("addOneAll 前: " + Arrays.toString(a));
        addOneAll(a);
        System.out.println("addOneAll 後: " + Arrays.toString(a));
    }
}
