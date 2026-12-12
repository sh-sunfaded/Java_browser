import java.util.ArrayList;
import java.util.Scanner;

interface Shape {
    String name();
    double area();
}

// TODO: Rectangle, Circle, Triangle クラスを作る

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<Shape> shapes = new ArrayList<>();
        while (sc.hasNext()) {
            String kind = sc.next();
            // TODO: kind に応じたインスタンスを shapes に追加する
        }
        // TODO: 名前と面積、合計を表示する
    }
}
