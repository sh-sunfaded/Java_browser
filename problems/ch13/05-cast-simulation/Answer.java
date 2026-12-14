import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

class InvalidChargeException extends Exception {
    InvalidChargeException(String message) {
        super(message);
    }
}

abstract class Mahoujin {
    protected final int diameter;

    Mahoujin(int diameter) { this.diameter = diameter; }

    abstract String kind();

    String describe() { return kind() + " 直径" + diameter; }
}

class FloorMahoujin extends Mahoujin {
    FloorMahoujin(int diameter) { super(diameter); }

    @Override
    String kind() { return "床の魔法陣"; }
}

class TiltedMahoujin extends Mahoujin {
    TiltedMahoujin(int diameter) { super(diameter); }

    @Override
    String kind() { return "上空の魔法陣"; }

    @Override
    String describe() { return kind() + " 直径" + diameter + " (傾き30°)"; }
}

class BeamMahoujin extends Mahoujin {
    private final int stage;

    BeamMahoujin(int stage) {
        super(0);
        this.stage = stage;
    }

    @Override
    String kind() { return "ビーム"; }

    @Override
    String describe() { return kind() + " 強化段階" + stage; }
}

public class Main {
    static Mahoujin create(String kind, int value) throws InvalidChargeException {
        switch (kind) {
            case "floor":
                if (value < 1 || value > 35) {
                    throw new InvalidChargeException("直径は 1〜35 です (" + value + ")");
                }
                return new FloorMahoujin(value);
            case "tilted":
                if (value < 1 || value > 35) {
                    throw new InvalidChargeException("直径は 1〜35 です (" + value + ")");
                }
                return new TiltedMahoujin(value);
            case "beam":
                if (value < 1) {
                    throw new InvalidChargeException("段階は 1 以上です (" + value + ")");
                }
                return new BeamMahoujin(value);
            default:
                throw new InvalidChargeException("不明な魔法陣です: " + kind);
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Mahoujin> circles = new ArrayList<>();
        int floor = 0, tilted = 0, beam = 0;
        while (sc.hasNext()) {
            String kind = sc.next();
            String value = sc.next();
            try {
                Mahoujin m = create(kind, Integer.parseInt(value));
                circles.add(m);
                System.out.println(m.describe());
                if (m instanceof FloorMahoujin) {
                    floor++;
                } else if (m instanceof TiltedMahoujin) {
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
        System.out.println("魔法陣: " + circles.size() + "個");
        System.out.println("床: " + floor + " / 上空: " + tilted + " / ビーム: " + beam);
    }
}
