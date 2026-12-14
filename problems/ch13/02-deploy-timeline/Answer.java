import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        for (int i = 0; i < n; i++) {
            int tick = sc.nextInt();
            switch (tick) {
                case 1:
                    System.out.println(tick + "tick: 足元 直径3 / 対象 直径12");
                    break;
                case 5:
                case 8:
                case 13:
                case 15: {
                    int d;
                    switch (tick) {
                        case 5:  d = 10; break;
                        case 8:  d = 15; break;
                        case 13: d = 20; break;
                        default: d = 35; break;
                    }
                    System.out.println(tick + "tick: 上空 直径" + d + " (傾き30°)");
                    break;
                }
                default:
                    if (tick >= 35) {
                        System.out.println(tick + "tick: ビーム強化 段階" + (tick - 34));
                    } else {
                        System.out.println(tick + "tick: 展開なし");
                    }
            }
        }
    }
}
