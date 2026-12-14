import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

class ResourceLocation {
    String namespace;
    String path;

    ResourceLocation(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }

    static ResourceLocation fromNamespaceAndPath(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}

class ModRegistry {
    static int totalRegistered = 0;
    final String modid;
    final List<String> names;

    ModRegistry(String modid) {
        this.modid = modid;
        this.names = new ArrayList<>();
    }

    void register(String name) {
        names.add(name);
        totalRegistered++;
    }

    String id(String name) {
        return ResourceLocation.fromNamespaceAndPath(modid, name).toString();
    }

    int count() {
        return names.size();
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        ModRegistry registry = new ModRegistry("hoshi_mod");
        for (int i = 0; i < n; i++) {
            String name = sc.next();
            registry.register(name);
            System.out.println("登録: " + registry.id(name));
        }
        System.out.println("登録数: " + registry.count() + "件 / 累計: " + ModRegistry.totalRegistered + "件");
    }
}
