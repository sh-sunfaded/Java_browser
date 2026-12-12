import java.util.Scanner;

class InsufficientBalanceException extends Exception {
    InsufficientBalanceException(String message) {
        super(message);
    }
}

class Wallet {
    private int balance;

    Wallet(int balance) {
        this.balance = balance;
    }

    void pay(int amount) throws InsufficientBalanceException {
        if (amount > balance) {
            throw new InsufficientBalanceException(
                "残高が不足しています (残高: " + balance + "円, 要求: " + amount + "円)");
        }
        balance -= amount;
        System.out.println(amount + "円支払いました (残高 " + balance + "円)");
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Wallet wallet = new Wallet(sc.nextInt());
        while (sc.hasNextInt()) {
            int amount = sc.nextInt();
            try {
                wallet.pay(amount);
            } catch (InsufficientBalanceException e) {
                System.out.println("エラー: " + e.getMessage());
            }
        }
    }
}
