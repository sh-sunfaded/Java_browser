import java.util.Scanner;

class Ticket {
    // TODO: フィールド、コンストラクタ、getCount を定義する

    static int getCount() {
        return 0; // TODO
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String name = sc.nextLine();
            if (name.isEmpty()) continue;
            // TODO: Ticket を作って表示する
        }
        System.out.println("発行枚数: " + Ticket.getCount());
    }
}
