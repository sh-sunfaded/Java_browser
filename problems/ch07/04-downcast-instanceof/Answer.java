import java.util.ArrayList;
import java.util.Scanner;

class Animal {
    protected String name;
    Animal(String name) { this.name = name; }
    void speak() { System.out.println(name + ": ..."); }
}

class Dog extends Animal {
    Dog(String name) { super(name); }
    @Override void speak() { System.out.println(name + ": ワン"); }
    void fetch() { System.out.println(name + "はボールを取ってきた"); }
}

class Cat extends Animal {
    Cat(String name) { super(name); }
    @Override void speak() { System.out.println(name + ": ニャー"); }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<Animal> list = new ArrayList<>();
        while (sc.hasNext()) {
            String kind = sc.next();
            String name = sc.next();
            list.add(kind.equals("dog") ? new Dog(name) : new Cat(name));
        }
        Animal[] animals = list.toArray(new Animal[0]);

        int dogs = 0;
        int cats = 0;
        for (Animal a : animals) {
            a.speak();                 // 実際の型のメソッドが呼ばれる
            if (a instanceof Dog) {
                Dog d = (Dog) a;       // ダウンキャスト
                d.fetch();
                dogs++;
            } else if (a instanceof Cat) {
                cats++;
            }
        }
        System.out.println("犬: " + dogs + "匹, 猫: " + cats + "匹");
    }
}
