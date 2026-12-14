import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

interface ModEvent {
    String name();
}

class RegisterItemsEvent implements ModEvent {
    @Override
    public String name() { return "アイテム登録イベント"; }
}

class AddCreativeTabEvent implements ModEvent {
    @Override
    public String name() { return "クリエイティブタブ追加イベント"; }
}

interface ModEventListener {
    void onEvent(ModEvent event);
}

class HoshiModListener implements ModEventListener {
    @Override
    public void onEvent(ModEvent event) {
        System.out.println("HoshiModリスナー: " + event.name());
    }
}

class ClientListener implements ModEventListener {
    @Override
    public void onEvent(ModEvent event) {
        if (event instanceof AddCreativeTabEvent) {
            System.out.println("クライアントリスナー: " + event.name());
        } else {
            System.out.println("クライアントリスナー: スキップ (" + event.name() + ")");
        }
    }
}

class EventBus {
    private final List<ModEventListener> listeners = new ArrayList<>();

    void addListener(ModEventListener l) {
        listeners.add(l);
    }

    void post(ModEvent e) {
        for (ModEventListener l : listeners) {
            l.onEvent(e);
        }
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        EventBus bus = new EventBus();
        bus.addListener(new HoshiModListener());
        bus.addListener(new ClientListener());
        int n = sc.nextInt();
        for (int i = 0; i < n; i++) {
            String kind = sc.next();
            ModEvent event;
            if (kind.equals("items")) {
                event = new RegisterItemsEvent();
            } else {
                event = new AddCreativeTabEvent();
            }
            bus.post(event);
        }
    }
}
