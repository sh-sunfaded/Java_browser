import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// TODO: InvalidChargeException を作る

abstract class Mahoujin {
    protected final int diameter;

    Mahoujin(int diameter) { this.diameter = diameter; }

    abstract String kind();

    String describe() { return kind() + " 直径" + diameter; }
}

// TODO: FloorMahoujin / TiltedMahoujin / BeamMahoujin を作る

public class Main {
    // TODO: create メソッド (範囲外や不明な種類で InvalidChargeException を投げる)

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Mahoujin> circles = new ArrayList<>();
        int floor = 0, tilted = 0, beam = 0;
        while (sc.hasNext()) {
            String kind = sc.next();
            String value = sc.next();
            // TODO: create して describe() を表示。エラー処理と個数カウントも行う
        }
        System.out.println("魔法陣: " + circles.size() + "個");
        System.out.println("床: " + floor + " / 上空: " + tilted + " / ビーム: " + beam);
    }
}
