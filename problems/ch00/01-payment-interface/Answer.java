import java.util.Scanner;

interface Payment {
    String name();
    int fee(int amount);
    default int total(int amount) {
        return amount + fee(amount);
    }
}

class Cash implements Payment {
    @Override
    public String name() { return "現金"; }
    @Override
    public int fee(int amount) { return 0; }
}

class CreditCard implements Payment {
    @Override
    public String name() { return "クレジットカード"; }
    @Override
    public int fee(int amount) { return amount * 3 / 100; }
}

class Convenience implements Payment {
    @Override
    public String name() { return "コンビニ払い"; }
    @Override
    public int fee(int amount) { return amount < 10000 ? 200 : 0; }
}

public class Main {
    static Payment create(String kind) {
        switch (kind) {
            case "cash": return new Cash();
            case "card": return new CreditCard();
            case "conv": return new Convenience();
            default: throw new IllegalArgumentException("不明な種類: " + kind);
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int sum = 0;
        for (int i = 0; i < n; i++) {
            String kind = sc.next();
            int amount = sc.nextInt();
            Payment p = create(kind);   // 変数の型はインタフェース
            int total = p.total(amount);
            System.out.println(p.name() + ": " + amount + "円 + 手数料 " + p.fee(amount) + "円 = " + total + "円");
            sum += total;
        }
        System.out.println("合計: " + sum + "円");
    }
}
