import java.util.Scanner;

interface Discount {
    int apply(int price);

    default String label() {
        return "割引";
    }
}

class NoDiscount implements Discount {
    public int apply(int price) {
        return price;
    }
}

class PercentOff implements Discount {
    private final int percent;

    PercentOff(int percent) {
        this.percent = percent;
    }

    public int apply(int price) {
        return price * (100 - percent) / 100;
    }

    @Override
    public String label() {
        return percent + "%引き";
    }
}

class FixedOff implements Discount {
    private final int yen;

    FixedOff(int yen) {
        this.yen = yen;
    }

    public int apply(int price) {
        return Math.max(price - yen, 0);
    }

    @Override
    public String label() {
        return yen + "円引き";
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int price = sc.nextInt();
        while (sc.hasNext()) {
            String kind = sc.next();
            Discount d = null;
            if (kind.equals("none")) {
                d = new NoDiscount();
            } else if (kind.equals("percent")) {
                d = new PercentOff(sc.nextInt());
            } else if (kind.equals("fixed")) {
                d = new FixedOff(sc.nextInt());
            }
            if (d != null) {
                System.out.println(d.label() + ": " + price + "円 → " + d.apply(price) + "円");
            }
        }
    }
}
