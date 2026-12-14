import java.util.Scanner;

// TODO: InvalidConfigException を作る

class ModConfig {
    private int lookRange = 100;
    private int beamStartTick = 35;
    private boolean debugItem = true;

    // TODO: set を実装する (範囲外は InvalidConfigException、不明なキーも InvalidConfigException)
    void set(String key, String value) {
    }

    int getLookRange() { return lookRange; }
    int getBeamStartTick() { return beamStartTick; }
    boolean isDebugItem() { return debugItem; }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ModConfig config = new ModConfig();
        int count = 0;
        while (sc.hasNext()) {
            String key = sc.next();
            String value = sc.next();
            // TODO: try-catch-finally で処理する
        }
        System.out.println("設定: look_range=" + config.getLookRange() + " beam_start=" + config.getBeamStartTick() + " debug_item=" + config.isDebugItem());
        System.out.println("処理件数: " + count + "件");
    }
}
