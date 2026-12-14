import java.util.Scanner;

class InvalidConfigException extends Exception {
    InvalidConfigException(String message) {
        super(message);
    }
}

class ModConfig {
    private int lookRange = 64;
    private int beamStartTick = 40;
    private boolean debugItem = false;

    void set(String key, String value) throws InvalidConfigException {
        switch (key) {
            case "look_range": {
                int v = Integer.parseInt(value);   // NumberFormatException は呼び出し元へ
                if (v < 1 || v > 100) {
                    throw new InvalidConfigException("look_range は 1〜100 です (" + value + ")");
                }
                lookRange = v;
                break;
            }
            case "beam_start": {
                int v = Integer.parseInt(value);
                if (v < 1 || v > 72000) {
                    throw new InvalidConfigException("beam_start は 1〜72000 です (" + value + ")");
                }
                beamStartTick = v;
                break;
            }
            case "debug_item": {
                if (value.equals("true")) {
                    debugItem = true;
                } else if (value.equals("false")) {
                    debugItem = false;
                } else {
                    throw new InvalidConfigException("debug_item は true か false です (" + value + ")");
                }
                break;
            }
            default:
                throw new InvalidConfigException("不明なキーです: " + key);
        }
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
            try {
                config.set(key, value);
                System.out.println("設定: " + key + " = " + value);
            } catch (NumberFormatException e) {
                System.out.println("エラー: 値が数値ではありません (" + value + ")");
            } catch (InvalidConfigException e) {
                System.out.println("エラー: " + e.getMessage());
            } finally {
                count++;
            }
        }
        System.out.println("設定: look_range=" + config.getLookRange() + " beam_start=" + config.getBeamStartTick() + " debug_item=" + config.isDebugItem());
        System.out.println("処理件数: " + count + "件");
    }
}
