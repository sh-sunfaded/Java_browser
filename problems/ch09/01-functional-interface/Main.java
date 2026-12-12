import java.util.Scanner;

@FunctionalInterface
interface Operation {
    int apply(int a, int b);
}

public class Main {
    static Operation find(String op) {
        // TODO: ラムダ式を返す
        return null;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNext()) {
            int a = sc.nextInt();
            String op = sc.next();
            int b = sc.nextInt();
            Operation f = find(op);
            if (f == null) {
                System.out.println("未対応の演算子: " + op);
            } else {
                System.out.println(a + " " + op + " " + b + " = " + f.apply(a, b));
            }
        }
    }
}
