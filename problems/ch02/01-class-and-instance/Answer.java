import java.util.Scanner;

class Car {
    String name;
    int speed;

    void accelerate(int amount) {
        speed += amount;
    }

    void show() {
        System.out.println(name + ": 時速" + speed + "km");
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String name = sc.nextLine();
        int n = sc.nextInt();

        Car car = new Car();   // インスタンス化
        car.name = name;

        for (int i = 0; i < n; i++) {
            int amount = sc.nextInt();
            car.accelerate(amount);
            car.show();
        }
    }
}
