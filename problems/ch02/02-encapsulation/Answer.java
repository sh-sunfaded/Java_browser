import java.util.Scanner;

class BankAccount {
    private int balance;

    void deposit(int amount) {
        if (amount <= 0) {
            System.out.println("入金額が不正です");
            return;
        }
        balance += amount;
    }

    void withdraw(int amount) {
        if (amount <= 0) {
            System.out.println("出金額が不正です");
        } else if (amount > balance) {
            System.out.println("残高不足です");
        } else {
            balance -= amount;
        }
    }

    int getBalance() {
        return balance;
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        BankAccount account = new BankAccount();
        while (sc.hasNext()) {
            String command = sc.next();
            if (command.equals("deposit")) {
                account.deposit(sc.nextInt());
            } else if (command.equals("withdraw")) {
                account.withdraw(sc.nextInt());
            } else if (command.equals("balance")) {
                System.out.println("残高: " + account.getBalance() + "円");
            }
        }
    }
}
