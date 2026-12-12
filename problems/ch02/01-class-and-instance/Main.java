import java.util.Scanner;

class Car {
    String name;
    int speed;

    void accelerate(int amount) {
        // TODO: speed に amount を加える
    }

    void show() {
        // TODO: 「名前: 時速○km」と表示する
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String name = sc.nextLine();
        int n = sc.nextInt();

        // TODO: Car のインスタンスを作り、name を設定する

        for (int i = 0; i < n; i++) {
            int amount = sc.nextInt();
            // TODO: 加速して状態を表示する
        }
    }
}
