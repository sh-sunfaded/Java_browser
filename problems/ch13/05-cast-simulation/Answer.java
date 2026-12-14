import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

class InvalidChargeException extends Exception {
    InvalidChargeException(String message) {
        super(message);
    }
}

abstract class Seijin {
    protected final int diameter;

    Seijin(int diameter) { this.diameter = diameter; }

    abstract String kind();

    String describe() { return kind() + " 直径" + diameter; }
}

class FloorSeijin extends Seijin {
    FloorSeijin(int diameter) { super(diameter); }

    @Override
    String kind() { return "床の星陣"; }
}

class TiltedSeijin extends Seijin {
    TiltedSeijin(int diameter) { super(diameter); }

    @Override
    String kind() { return "上空の星陣"; }

    @Override
    String describe() { return kind() + " 直径" + diameter + " (傾き45°)"; }
}

class BeamSeijin extends Seijin {
    private final int stage;

    BeamSeijin(int stage) {
        super(0);
        this.stage = stage;
    }

    @Override
    String kind() { return "ビーム"; }

    @Override
    String describe() { return kind() + " 強化段階" + stage; }
}

public class Main {
    static Seijin create(String kind, int value) throws InvalidChargeException {
        switch (kind) {
            case "floor":
                if (value < 1 || value > 40) {
                    throw new InvalidChargeException("直径は 1〜40 です (" + value + ")");
                }
                return new FloorSeijin(value);
            case "tilted":
                if (value < 1 || value > 40) {
                    throw new InvalidChargeException("直径は 1〜40 です (" + value + ")");
                }
                return new TiltedSeijin(value);
            case "beam":
                if (value < 1) {
                    throw new InvalidChargeException("段階は 1 以上です (" + value + ")");
                }
                return new BeamSeijin(value);
            default:
                throw new InvalidChargeException("不明な星陣です: " + kind);
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Seijin> circles = new ArrayList<>();
        int floor = 0, tilted = 0, beam = 0;
        while (sc.hasNext()) {
            String kind = sc.next();
            String value = sc.next();
            try {
                Seijin m = create(kind, Integer.parseInt(value));
                circles.add(m);
                System.out.println(m.describe());
                if (m instanceof FloorSeijin) {
                    floor++;
                } else if (m instanceof TiltedSeijin) {
                    tilted++;
                } else {
                    beam++;
                }
            } catch (NumberFormatException e) {
                System.out.println("エラー: 値が数値ではありません (" + value + ")");
            } catch (InvalidChargeException e) {
                System.out.println("エラー: " + e.getMessage());
            }
        }
        System.out.println("星陣: " + circles.size() + "個");
        System.out.println("床: " + floor + " / 上空: " + tilted + " / ビーム: " + beam);
    }
}
