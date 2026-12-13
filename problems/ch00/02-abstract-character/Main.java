import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

abstract class Character {
    private final String name;
    Character(String name) { this.name = name; }
    String getName() { return name; }

    abstract String job();
    abstract int power();

    String action() { return "攻撃"; }
    boolean heals() { return false; }

    @Override
    public String toString() { return job() + "「" + name + "」"; }
}

// TODO: Warrior, Mage, Healer クラスを作る (extends Character)

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        List<Character> party = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String job = sc.next();
            String name = sc.next();
            int value = sc.nextInt();
            // TODO: job に応じたインスタンスを party に追加する
        }
        // TODO: 1 人ずつ表示し、ダメージ合計と回復合計を表示する
    }
}
