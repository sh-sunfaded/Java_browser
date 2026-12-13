import java.util.Scanner;

// TODO: InsufficientBalanceException を作る

class Account {
    private int balance = 0;

    void deposit(int amount) {
        // TODO
    }

    // TODO: throws を付けて、残高不足なら例外を投げる
    void withdraw(int amount) {
    }

    int getBalance() {
        return balance;
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Account account = new Account();
        int count = 0;
        while (sc.hasNext()) {
            String command = sc.next();
            String value = sc.next();
            // TODO: try-catch-finally で処理する
        }
        System.out.println("最終残高: " + account.getBalance() + "円");
        System.out.println("処理件数: " + count + "件");
    }
}
