import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        for (int i = 0; i < n; i++) {
            int tick = sc.nextInt();
            switch (tick) {
                case 2:
                    System.out.println(tick + "tick: 足元 直径4 / 対象 直径8");
                    break;
                case 6:
                case 10:
                case 14:
                case 18: {
                    int d;
                    switch (tick) {
                        case 6:  d = 12; break;
                        case 10: d = 16; break;
                        case 14: d = 24; break;
                        default: d = 40; break;
                    }
                    System.out.println(tick + "tick: 上空 直径" + d + " (傾き45°)");
                    break;
                }
                default:
                    if (tick >= 40) {
                        System.out.println(tick + "tick: ビーム強化 段階" + (tick - 39));
                    } else {
                        System.out.println(tick + "tick: 展開なし");
                    }
            }
        }
    }
}
