import java.util.Scanner;

interface Discount {
    int apply(int price);

    default String label() {
        return "割引";
    }
}

// TODO: NoDiscount, PercentOff, FixedOff

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int price = sc.nextInt();
        while (sc.hasNext()) {
            String kind = sc.next();
            Discount d = null;
            // TODO
            if (d != null) {
                System.out.println(d.label() + ": " + price + "円 → " + d.apply(price) + "円");
            }
        }
    }
}
