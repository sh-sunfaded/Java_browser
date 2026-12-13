import java.util.Scanner;

class InsufficientBalanceException extends Exception {
    InsufficientBalanceException(String message) {
        super(message);
    }
}

class Account {
    private int balance = 0;

    void deposit(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("金額は1円以上にしてください");
        }
        balance += amount;
    }

    void withdraw(int amount) throws InsufficientBalanceException {
        if (amount <= 0) {
            throw new IllegalArgumentException("金額は1円以上にしてください");
        }
        if (amount > balance) {
            throw new InsufficientBalanceException("残高不足です (残高 " + balance + "円)");
        }
        balance -= amount;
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
            try {
                int amount = Integer.parseInt(value);
                switch (command) {
                    case "deposit":
                        account.deposit(amount);
                        break;
                    case "withdraw":
                        account.withdraw(amount);
                        break;
                    default:
                        throw new IllegalArgumentException("不明な命令です: " + command);
                }
                System.out.println("残高: " + account.getBalance() + "円");
            } catch (NumberFormatException e) {          // サブクラスを先に書く
                System.out.println("エラー: 金額が数値ではありません (" + value + ")");
            } catch (IllegalArgumentException | InsufficientBalanceException e) {
                System.out.println("エラー: " + e.getMessage());
            } finally {
                count++;
            }
        }
        System.out.println("最終残高: " + account.getBalance() + "円");
        System.out.println("処理件数: " + count + "件");
    }
}
