import java.util.Scanner;

class BankAccount {
    // TODO: 残高を private なフィールドで持つ

    void deposit(int amount) {
        // TODO
    }

    void withdraw(int amount) {
        // TODO
    }

    int getBalance() {
        return 0; // TODO
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        BankAccount account = new BankAccount();
        while (sc.hasNext()) {
            String command = sc.next();
            // TODO: command に応じて deposit / withdraw / balance を処理する
        }
    }
}
