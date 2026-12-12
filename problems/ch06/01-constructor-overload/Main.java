import java.util.Scanner;

class Rect {
    private int width;
    private int height;

    // TODO: 3 つのコンストラクタを定義する

    int area() {
        return width * height;
    }

    String describe() {
        return width + " x " + height + " = " + area();
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;
            String[] t = line.split(" +");
            Rect r = null;
            // TODO: t.length に応じてコンストラクタを使い分ける
            if (r != null) System.out.println(r.describe());
        }
    }
}
