import java.util.Scanner;

interface Payment {
    String name();
    int fee(int amount);
    default int total(int amount) {
        return amount + fee(amount);
    }
}

// TODO: Cash, CreditCard, Convenience クラスを作る (implements Payment)

public class Main {
    // TODO: kind に応じた Payment を返す
    static Payment create(String kind) {
        return null;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int sum = 0;
        for (int i = 0; i < n; i++) {
            String kind = sc.next();
            int amount = sc.nextInt();
            // TODO: create(kind) で Payment を作り、1 行表示して sum に加える
        }
        System.out.println("合計: " + sum + "円");
    }
}
