import java.util.ArrayList;
import java.util.Scanner;

record Item(String name, int price, int quantity) {
    Item {
        if (price < 0 || quantity < 0) {
            throw new IllegalArgumentException("負の値は指定できません");
        }
    }

    int subtotal() {
        return price * quantity;
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<Item> items = new ArrayList<>();
        while (sc.hasNext()) {
            String name = sc.next();
            int price = sc.nextInt();
            int quantity = sc.nextInt();
            try {
                Item item = new Item(name, price, quantity);
                items.add(item);
                System.out.println(item);
            } catch (IllegalArgumentException e) {
                System.out.println("不正なデータ: " + name);
            }
        }
        int total = 0;
        for (Item item : items) {
            total += item.subtotal();
        }
        System.out.println("合計: " + total + "円");
    }
}
