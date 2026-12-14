import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

interface ModEvent {
    String name();
}

// TODO: RegisterItemsEvent / AddCreativeTabEvent

interface ModEventListener {
    void onEvent(ModEvent event);
}

// TODO: HoshiModListener / ClientListener

class EventBus {
    private final List<ModEventListener> listeners = new ArrayList<>();

    void addListener(ModEventListener l) {
        listeners.add(l);
    }

    // TODO: post (登録順に onEvent を呼ぶ)
    void post(ModEvent e) {
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        EventBus bus = new EventBus();
        // TODO: HoshiModListener → ClientListener の順に addListener する
        int n = sc.nextInt();
        for (int i = 0; i < n; i++) {
            String kind = sc.next();
            // TODO: 種類に応じた ModEvent を作って bus.post する
        }
    }
}
