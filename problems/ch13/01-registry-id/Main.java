import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

class ResourceLocation {
    String namespace;
    String path;

    // TODO: コンストラクタ

    // TODO: static ファクトリメソッド fromNamespaceAndPath

    @Override
    public String toString() {
        // TODO: "namespace:path" を返す
        return "";
    }
}

class ModRegistry {
    static int totalRegistered = 0;
    final String modid;
    final List<String> names;

    ModRegistry(String modid) {
        this.modid = modid;
        // TODO: names を空のリストに初期化する
        this.names = null;
    }

    // TODO: register / id / count を実装する

    void register(String name) {
    }

    String id(String name) {
        return "";
    }

    int count() {
        return 0;
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        ModRegistry registry = new ModRegistry("hoshi_mod");
        for (int i = 0; i < n; i++) {
            String name = sc.next();
            // TODO: register して「登録: id(name)」を表示する
        }
        // TODO: 「登録数: ○件 / 累計: ○件」を表示する
        System.out.println("登録数: " + registry.count() + "件 / 累計: " + ModRegistry.totalRegistered + "件");
    }
}
