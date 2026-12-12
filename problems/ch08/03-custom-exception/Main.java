import java.util.Scanner;

// TODO: InsufficientBalanceException クラス

class Wallet {
    private int balance;

    Wallet(int balance) {
        this.balance = balance;
    }

    void pay(int amount) {
        // TODO: 残高不足なら例外をスローする
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Wallet wallet = new Wallet(sc.nextInt());
        while (sc.hasNextInt()) {
            int amount = sc.nextInt();
            wallet.pay(amount); // TODO: 例外を catch する
        }
    }
}
