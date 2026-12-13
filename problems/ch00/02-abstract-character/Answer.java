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

class Warrior extends Character {
    private final int strength;
    Warrior(String name, int strength) {
        super(name);
        this.strength = strength;
    }
    @Override
    String job() { return "戦士"; }
    @Override
    int power() { return strength * 2; }
}

class Mage extends Character {
    private final int magic;
    Mage(String name, int magic) {
        super(name);
        this.magic = magic;
    }
    @Override
    String job() { return "魔法使い"; }
    @Override
    int power() { return magic * 3; }
    @Override
    String action() { return "魔法"; }
}

class Healer extends Character {
    private final int heal;
    Healer(String name, int heal) {
        super(name);
        this.heal = heal;
    }
    @Override
    String job() { return "僧侶"; }
    @Override
    int power() { return heal; }
    @Override
    String action() { return "回復"; }
    @Override
    boolean heals() { return true; }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        List<Character> party = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String job = sc.next();
            String name = sc.next();
            int value = sc.nextInt();
            switch (job) {
                case "warrior": party.add(new Warrior(name, value)); break;
                case "mage":    party.add(new Mage(name, value)); break;
                case "healer":  party.add(new Healer(name, value)); break;
            }
        }
        int damage = 0;
        int heal = 0;
        for (Character c : party) {
            System.out.println(c + "の" + c.action() + ": " + c.power());
            if (c.heals()) {
                heal += c.power();
            } else {
                damage += c.power();
            }
        }
        System.out.println("ダメージ合計: " + damage);
        System.out.println("回復合計: " + heal);
    }
}
