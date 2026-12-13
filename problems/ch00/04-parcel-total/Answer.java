import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

interface Deliverable {
    int fee();
    String label();
}

class InvalidParcelException extends Exception {
    InvalidParcelException(String message) {
        super(message);
    }
}

abstract class Parcel implements Deliverable {
    protected final int weight;

    Parcel(int weight, int maxWeight) throws InvalidParcelException {
        if (weight < 1 || weight > maxWeight) {
            throw new InvalidParcelException(type() + "は 1〜" + maxWeight + "kg までです (" + weight + "kg)");
        }
        this.weight = weight;
    }

    abstract String type();

    @Override
    public String label() {
        return type() + " " + weight + "kg";
    }
}

class NormalParcel extends Parcel {
    NormalParcel(int weight) throws InvalidParcelException {
        this(weight, 30);
    }
    protected NormalParcel(int weight, int maxWeight) throws InvalidParcelException {
        super(weight, maxWeight);
    }
    @Override
    String type() { return "通常便"; }
    @Override
    public int fee() { return 500 + weight * 100; }
}

class CoolParcel extends NormalParcel {
    CoolParcel(int weight) throws InvalidParcelException {
        super(weight, 20);
    }
    @Override
    String type() { return "クール便"; }
    @Override
    public int fee() { return super.fee() + 300; }
}

class ExpressParcel extends Parcel {
    ExpressParcel(int weight) throws InvalidParcelException {
        super(weight, 10);
    }
    @Override
    String type() { return "速達便"; }
    @Override
    public int fee() { return 1500; }
}

public class Main {
    static Deliverable create(String kind, int weight) throws InvalidParcelException {
        switch (kind) {
            case "normal":  return new NormalParcel(weight);
            case "cool":    return new CoolParcel(weight);
            case "express": return new ExpressParcel(weight);
            default: throw new InvalidParcelException("不明な種類です: " + kind);
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Deliverable> accepted = new ArrayList<>();
        while (sc.hasNext()) {
            String kind = sc.next();
            String value = sc.next();
            try {
                Deliverable d = create(kind, Integer.parseInt(value));
                accepted.add(d);
                System.out.println(d.label() + ": " + d.fee() + "円");
            } catch (NumberFormatException e) {
                System.out.println("エラー: 重さが数値ではありません (" + value + ")");
            } catch (InvalidParcelException e) {
                System.out.println("エラー: " + e.getMessage());
            }
        }
        int total = 0;
        for (Deliverable d : accepted) {
            total += d.fee();
        }
        System.out.println("受付: " + accepted.size() + "件 / 合計: " + total + "円");
    }
}
